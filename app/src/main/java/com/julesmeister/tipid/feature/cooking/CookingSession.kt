package com.julesmeister.tipid.feature.cooking

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.julesmeister.tipid.feature.home.PantryRecipe
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.julesmeister.tipid.domain.repository.RecipeRepository

/** A countdown for one recipe step. While running, endsAtMillis is set; while paused, remainingSeconds holds the time. */
data class CookingStepTimer(
    val durationSeconds: Int,
    val endsAtMillis: Long?,
    val remainingSeconds: Int,
    val alerted: Boolean = false
) {
    val running: Boolean get() = endsAtMillis != null

    fun remaining(now: Long): Int =
        endsAtMillis?.let { ((it - now + 999L) / 1000L).toInt().coerceAtLeast(0) } ?: remainingSeconds

    fun done(now: Long): Boolean = running && remaining(now) == 0
}

/** One meal being cooked right now. Saved on the device so it survives closing the app. */
data class CookingSession(
    val mealId: String,
    val recipeId: String,
    val title: String,
    val servings: Int,
    val steps: List<String>,
    val current: Int,
    val startedAtMillis: Long,
    val expanded: Boolean,
    val timers: Map<Int, CookingStepTimer>,
    val estimates: Map<Int, Int> = emptyMap()
) {
    val isLastStep: Boolean get() = current >= steps.lastIndex
}

object CookingSessionLogic {
    private val durationPattern = Regex(
        "(\\d+(?:\\.\\d+)?)\\s*(?:(?:-|to|\\u2013)\\s*(\\d+(?:\\.\\d+)?)\\s*)?" +
            "(hours?|hrs?|hr|h|minutes?|mins?|min|m|seconds?|secs?|sec|s)\\b",
        RegexOption.IGNORE_CASE
    )

    /** Reads a time from step text, like "simmer 20 to 25 minutes" (uses the upper bound). */
    fun suggestedSeconds(step: String): Int? {
        val match = durationPattern.find(step) ?: return null
        val amount = (match.groupValues[2].ifBlank { match.groupValues[1] }).toDoubleOrNull() ?: return null
        val unit = match.groupValues[3].lowercase()
        val seconds = when {
            unit.startsWith("h") -> amount * 3600.0
            unit.startsWith("s") -> amount
            else -> amount * 60.0
        }.toInt()
        return seconds.takeIf { it in 5..(12 * 3600) }
    }

    fun newTimer(seconds: Int): CookingStepTimer =
        CookingStepTimer(seconds.coerceIn(5, 12 * 3600), null, seconds.coerceIn(5, 12 * 3600))

    fun start(timer: CookingStepTimer, now: Long): CookingStepTimer {
        if (timer.running) return timer
        val left = if (timer.remainingSeconds <= 0) timer.durationSeconds else timer.remainingSeconds
        return timer.copy(endsAtMillis = now + left * 1000L, remainingSeconds = left, alerted = false)
    }

    fun pause(timer: CookingStepTimer, now: Long): CookingStepTimer =
        if (!timer.running) timer else timer.copy(endsAtMillis = null, remainingSeconds = timer.remaining(now))

    fun reset(timer: CookingStepTimer): CookingStepTimer =
        timer.copy(endsAtMillis = null, remainingSeconds = timer.durationSeconds, alerted = false)

    /** Adds or removes time. A running timer keeps running from its new end time. */
    fun adjust(timer: CookingStepTimer, deltaSeconds: Int, now: Long): CookingStepTimer {
        val left = (timer.remaining(now) + deltaSeconds).coerceIn(0, 12 * 3600)
        val duration = (timer.durationSeconds + deltaSeconds).coerceIn(5, 12 * 3600)
        return if (timer.running) {
            timer.copy(durationSeconds = duration, endsAtMillis = now + left * 1000L, alerted = left == 0 && timer.alerted)
        } else {
            timer.copy(durationSeconds = duration, remainingSeconds = left)
        }
    }

    fun clock(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    /** Sets the time left (for the draggable bar). The planned duration only grows if needed. */
    fun setRemaining(timer: CookingStepTimer, seconds: Int, now: Long): CookingStepTimer {
        val left = seconds.coerceIn(0, 12 * 3600)
        val duration = maxOf(timer.durationSeconds, left).coerceAtLeast(5)
        return if (timer.running) {
            timer.copy(durationSeconds = duration, endsAtMillis = now + left * 1000L, alerted = false)
        } else {
            timer.copy(durationSeconds = duration, remainingSeconds = left, alerted = false)
        }
    }

    /** Sets a whole new length from the dial. A running timer keeps running from the new length. */
    fun dial(timer: CookingStepTimer?, seconds: Int, now: Long): CookingStepTimer {
        val total = seconds.coerceIn(5, 12 * 3600)
        if (timer == null) return newTimer(total)
        return if (timer.running) {
            timer.copy(durationSeconds = total, endsAtMillis = now + total * 1000L, alerted = false)
        } else {
            timer.copy(durationSeconds = total, remainingSeconds = total, alerted = false)
        }
    }

    private const val PROMPT_MARKER = "Reply with one line per step and nothing else"

    private val stepTimePattern = Regex(
        "(?i)(?:step\\s*)?(\\d+)\\s*[|:)\\-]\\s*(\\d+(?:\\.\\d+)?)\\s*" +
            "(hours?|hrs?|h|seconds?|secs?|s|minutes?|mins?|min|m)?"
    )

    /** Prompt for an external AI to estimate how long each step takes. */
    fun stepTimesPrompt(title: String, steps: List<String>): String = buildString {
        append("Estimate how long each step of this recipe takes a home cook, in minutes.\n")
        append("Recipe: ").append(title).append("\n\n")
        steps.forEachIndexed { i, step -> append(i + 1).append(". ").append(step).append("\n") }
        append("\n").append(PROMPT_MARKER).append(", exactly like:\nSTEP 1 | 5\nSTEP 2 | 12\n")
    }

    /** Reads an AI reply like "STEP 2 | 12" into step index to seconds. Rejects the prompt itself. */
    fun parseStepTimes(text: String, stepCount: Int): Map<Int, Int> {
        if (text.contains(PROMPT_MARKER)) return emptyMap()
        val out = LinkedHashMap<Int, Int>()
        text.lines().forEach { line ->
            val match = stepTimePattern.find(line.trim()) ?: return@forEach
            val step = match.groupValues[1].toIntOrNull() ?: return@forEach
            val amount = match.groupValues[2].toDoubleOrNull() ?: return@forEach
            val unit = match.groupValues[3].lowercase()
            val seconds = when {
                unit.startsWith("h") -> amount * 3600.0
                unit.startsWith("s") -> amount
                else -> amount * 60.0
            }.toInt()
            if (step in 1..stepCount && seconds in 5..(12 * 3600)) out[step - 1] = seconds
        }
        return out
    }

    /** Maps per-step seconds from the stored recipe onto the trimmed, non-blank steps cooking mode uses. */
    fun stepSecondsForSteps(recipeSteps: List<String>, seconds: Map<Int, Int>): Map<Int, Int> {
        val result = LinkedHashMap<Int, Int>()
        var next = 0
        recipeSteps.forEachIndexed { index, step ->
            if (step.isBlank()) return@forEachIndexed
            seconds[index]?.takeIf { it > 0 }?.let { result[next] = it }
            next += 1
        }
        return result
    }

    fun encodeEstimates(estimates: Map<Int, Int>): String =
        estimates.entries.joinToString(";") { it.key.toString() + ":" + it.value }

    fun decodeEstimates(text: String?): Map<Int, Int> {
        if (text.isNullOrBlank()) return emptyMap()
        return text.split(";").mapNotNull { part ->
            val v = part.split(":")
            val index = v.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
            val seconds = v.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            index to seconds
        }.toMap()
    }

    fun encodeTimers(timers: Map<Int, CookingStepTimer>): String =
        timers.entries.joinToString(";") { (index, t) ->
            listOf(index, t.durationSeconds, t.endsAtMillis ?: -1L, t.remainingSeconds, if (t.alerted) 1 else 0)
                .joinToString(",")
        }

    fun decodeTimers(text: String?): Map<Int, CookingStepTimer> {
        if (text.isNullOrBlank()) return emptyMap()
        return text.split(';').mapNotNull { part ->
            val v = part.split(',')
            if (v.size != 5) return@mapNotNull null
            val index = v[0].toIntOrNull() ?: return@mapNotNull null
            val ends = v[2].toLongOrNull() ?: return@mapNotNull null
            index to CookingStepTimer(
                durationSeconds = v[1].toIntOrNull() ?: return@mapNotNull null,
                endsAtMillis = ends.takeIf { it >= 0L },
                remainingSeconds = v[3].toIntOrNull() ?: return@mapNotNull null,
                alerted = v[4] == "1"
            )
        }.toMap()
    }
}

/** Holds the one active cooking session for the whole app and schedules step alarms. */
@Singleton
class CookingSessionStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val recipes: RecipeRepository
) {
    private val prefs = context.getSharedPreferences("tipid_cooking_session", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(load())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val session: StateFlow<CookingSession?> = state.asStateFlow()

    fun start(mealId: String, recipe: PantryRecipe, servings: Int) {
        val steps = recipe.steps.map { it.trim() }.filter { it.isNotEmpty() }
        if (steps.isEmpty()) return
        val fromRecipe = CookingSessionLogic.stepSecondsForSteps(recipe.steps, recipe.stepSeconds)
        val saved = loadStepTimes(recipe.id, steps)
        save(
            CookingSession(
                mealId = mealId, recipeId = recipe.id, title = recipe.name, servings = servings,
                steps = steps, current = 0, startedAtMillis = System.currentTimeMillis(),
                expanded = true, timers = emptyMap(), estimates = saved + fromRecipe
            )
        )
        val missing = saved.filterKeys { it !in fromRecipe }
        if (missing.isNotEmpty()) rememberStepTimes(missing)
    }

    private val stepTimes = context.getSharedPreferences("tipid_step_times", Context.MODE_PRIVATE)

    private fun stepKey(recipeId: String, step: String): String = recipeId + "|" + step.trim().lowercase().hashCode()

    /** Saved step times for a recipe, matched by step text so edited steps drop their old time. */
    fun loadStepTimes(recipeId: String, steps: List<String>): Map<Int, Int> =
        steps.mapIndexedNotNull { i, step -> stepTimes.getInt(stepKey(recipeId, step), -1).takeIf { it > 0 }?.let { i to it } }.toMap()

    /** Remembers step times for this recipe beyond the current session. */
    fun rememberStepTimes(times: Map<Int, Int>) {
        val session = state.value ?: return
        if (session.recipeId.isBlank()) return
        val edit = stepTimes.edit()
        times.forEach { (i, seconds) -> session.steps.getOrNull(i)?.let { edit.putInt(stepKey(session.recipeId, it), seconds) } }
        edit.apply()
        val recipeId = session.recipeId
        scope.launch { runCatching { recipes.setStepSeconds(recipeId, times) } }
    }

    fun update(transform: (CookingSession) -> CookingSession) {
        val current = state.value ?: return
        save(transform(current))
    }

    fun clear() {
        cancelAlarms(state.value)
        prefs.edit().clear().apply()
        state.value = null
    }

    private fun save(session: CookingSession) {
        cancelAlarms(state.value)
        prefs.edit()
            .putString("mealId", session.mealId)
            .putString("recipeId", session.recipeId)
            .putString("title", session.title)
            .putInt("servings", session.servings)
            .putString("steps", session.steps.joinToString("\u001F"))
            .putInt("current", session.current)
            .putLong("startedAt", session.startedAtMillis)
            .putBoolean("expanded", session.expanded)
            .putString("timers", CookingSessionLogic.encodeTimers(session.timers))
            .putString("estimates", CookingSessionLogic.encodeEstimates(session.estimates))
            .apply()
        state.value = session
        scheduleAlarms(session)
    }

    private fun load(): CookingSession? {
        val mealId = prefs.getString("mealId", null) ?: return null
        val steps = prefs.getString("steps", null)?.split('\u001F')?.filter { it.isNotBlank() } ?: return null
        if (steps.isEmpty()) return null
        return CookingSession(
            mealId = mealId,
            recipeId = prefs.getString("recipeId", "") ?: "",
            title = prefs.getString("title", "Cooking") ?: "Cooking",
            servings = prefs.getInt("servings", 2),
            steps = steps,
            current = prefs.getInt("current", 0).coerceIn(0, steps.lastIndex),
            startedAtMillis = prefs.getLong("startedAt", System.currentTimeMillis()),
            expanded = prefs.getBoolean("expanded", false),
            timers = CookingSessionLogic.decodeTimers(prefs.getString("timers", null)),
            estimates = CookingSessionLogic.decodeEstimates(prefs.getString("estimates", null))
        )
    }

    private fun alarmIntent(index: Int, session: CookingSession?): PendingIntent {
        val intent = Intent(context, CookingTimerReceiver::class.java)
            .putExtra(CookingTimerReceiver.EXTRA_TITLE, session?.title ?: "Tipid")
            .putExtra(CookingTimerReceiver.EXTRA_STEP, index)
            .putExtra(CookingTimerReceiver.EXTRA_TEXT, session?.steps?.getOrNull(index) ?: "")
        return PendingIntent.getBroadcast(
            context, 7100 + index, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun cancelAlarms(session: CookingSession?) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        session?.timers?.keys?.forEach { manager.cancel(alarmIntent(it, session)) }
    }

    private fun scheduleAlarms(session: CookingSession) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        session.timers.forEach { (index, timer) ->
            val ends = timer.endsAtMillis ?: return@forEach
            if (ends <= now || timer.alerted) return@forEach
            val pending = alarmIntent(index, session)
            runCatching {
                if (Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms()) {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ends, pending)
                } else {
                    manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ends, pending)
                }
            }
        }
    }
}
