package com.julesmeister.tipid.feature.cooking

import android.Manifest
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.feature.grocery.MealThumbnail
import com.julesmeister.tipid.feature.planner.CalendarViewModel
import com.julesmeister.tipid.feature.planner.CookMealSheet
import com.julesmeister.tipid.feature.planner.MealRatingSheet
import com.julesmeister.tipid.feature.planner.MealRatingViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay

@HiltViewModel
class CookingSessionViewModel @Inject constructor(
    private val store: CookingSessionStore
) : ViewModel() {
    val session = store.session

    fun expand(expanded: Boolean) = store.update { it.copy(expanded = expanded) }
    fun goTo(index: Int) = store.update { it.copy(current = index.coerceIn(0, it.steps.lastIndex)) }

    fun setTimer(index: Int, seconds: Int) = store.update {
        val timer = CookingSessionLogic.start(CookingSessionLogic.newTimer(seconds), System.currentTimeMillis())
        it.copy(timers = it.timers + (index to timer))
    }

    fun toggleTimer(index: Int) = edit(index) { timer, now ->
        if (timer.running) CookingSessionLogic.pause(timer, now) else CookingSessionLogic.start(timer, now)
    }

    fun adjustTimer(index: Int, delta: Int) = edit(index) { timer, now -> CookingSessionLogic.adjust(timer, delta, now) }
    fun resetTimer(index: Int) = edit(index) { timer, _ -> CookingSessionLogic.reset(timer) }
    fun markAlerted(index: Int) = edit(index) { timer, _ -> timer.copy(alerted = true) }
    fun removeTimer(index: Int) = store.update { it.copy(timers = it.timers - index) }
    fun setRemaining(index: Int, seconds: Int) = edit(index) { timer, now -> CookingSessionLogic.setRemaining(timer, seconds, now) }
    fun dialTimer(index: Int, seconds: Int) {
        if (seconds < 5) return
        store.update {
            it.copy(
                timers = it.timers + (index to CookingSessionLogic.dial(it.timers[index], seconds, System.currentTimeMillis())),
                estimates = it.estimates + (index to seconds)
            )
        }
        store.rememberStepTimes(mapOf(index to seconds))
    }
    fun setEstimates(estimates: Map<Int, Int>) {
        store.update { it.copy(estimates = it.estimates + estimates) }
        store.rememberStepTimes(estimates)
    }
    fun clear() = store.clear()

    private fun edit(index: Int, change: (CookingStepTimer, Long) -> CookingStepTimer) = store.update { session ->
        val timer = session.timers[index] ?: return@update session
        session.copy(timers = session.timers + (index to change(timer, System.currentTimeMillis())))
    }
}

/**
 * App-wide cooking layer: the full cooking screen, a floating mini player when minimized,
 * step alarms, and the existing "record cooked meal" sheet when cooking is finished.
 */
@Composable
fun BoxScope.CookingModeHost() {
    val model: CookingSessionViewModel = hiltViewModel()
    val calendar: CalendarViewModel = hiltViewModel()
    val ratingModel: MealRatingViewModel = hiltViewModel()
    val session by model.session.collectAsStateWithLifecycle()
    val cookState by calendar.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    LaunchedEffect(session != null) {
        while (session != null) {
            now = System.currentTimeMillis()
            delay(500L)
        }
    }
    val active = session
    LaunchedEffect(active?.timers, now / 1000L) {
        active?.timers?.forEach { (index, timer) ->
            if (timer.done(now) && !timer.alerted) {
                model.markAlerted(index)
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                runCatching {
                    CookingAlarmPlayer.play(context)
                }
            }
        }
    }
    LaunchedEffect(cookState.ratingPrompt?.cookedMealId) {
        if (cookState.ratingPrompt != null) model.clear()
    }
    LaunchedEffect(cookState.cookingMessage) {
        val message = cookState.cookingMessage
        if (message != null) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            calendar.consumeCookingMessage()
        }
    }

    fun askForNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (active != null && active.expanded) {
        CookingModeScreen(
            session = active,
            now = { now },
            actions = CookingModeActions(
                onMinimize = { model.expand(false) },
                onGoTo = model::goTo,
                onSetTimer = { index, seconds -> askForNotifications(); model.setTimer(index, seconds) },
                onToggleTimer = { askForNotifications(); model.toggleTimer(it) },
                onAdjustTimer = model::adjustTimer,
                onResetTimer = model::resetTimer,
                onRemoveTimer = model::removeTimer,
                onFinish = {
                    model.expand(false)
                    calendar.openCookingSheet(active.mealId, active.recipeId, active.servings)
                },
                onDiscard = { CookingAlarmPlayer.stop(); model.clear() },
                onSetRemaining = model::setRemaining,
                onDialTimer = model::dialTimer,
                onSetEstimates = model::setEstimates,
                onStopAlarm = { CookingAlarmPlayer.stop() }
            )
        )
    }

    AnimatedVisibility(
        visible = active != null && !active.expanded && cookState.cookingEditor == null,
        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 92.dp, start = 16.dp, end = 16.dp),
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        if (active != null) CookingMiniPlayer(active, now, onOpen = { model.expand(true) })
    }

    cookState.cookingEditor?.let { editor ->
        CookMealSheet(
            editor = editor,
            onQuantityChange = calendar::updateCookingQuantity,
            onComplete = calendar::completeCooking,
            onDismiss = calendar::closeCooking
        )
    }
    cookState.ratingPrompt?.let { prompt ->
        MealRatingSheet(
            mealName = prompt.recipeName,
            initialStars = 0,
            initialReview = "",
            onSave = { stars, review ->
                ratingModel.save(prompt.cookedMealId, prompt.recipeId, prompt.recipeName, stars, review)
                calendar.dismissRatingPrompt()
            },
            onClear = null,
            onDismiss = calendar::dismissRatingPrompt
        )
    }
}

@Composable
private fun CookingMiniPlayer(session: CookingSession, now: Long, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val running = session.timers.filterValues { it.running }.minByOrNull { it.value.remaining(now) }
    val done = session.timers.values.any { it.done(now) }
    Surface(
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClickLabel = "Open cooking", onClick = onOpen),
        shape = RoundedCornerShape(24.dp),
        color = colors.inverseSurface,
        contentColor = colors.inverseOnSurface,
        shadowElevation = 10.dp
    ) {
        Column {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 14.dp, top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MealThumbnail(recipeId = session.recipeId, seed = session.title.hashCode(), size = 44.dp, description = session.title)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cooking \u00B7 Step " + (session.current + 1) + " of " + session.steps.size,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inverseOnSurface.copy(alpha = 0.7f)
                    )
                    Text(text = session.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = session.steps[session.current],
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = colors.inverseOnSurface.copy(alpha = 0.8f)
                    )
                }
                if (running != null || done) {
                    Box(
                        modifier = Modifier.clip(CircleShape)
                            .background(if (done) colors.error else colors.inversePrimary.copy(alpha = 0.22f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (done) "Time's up" else "\u23F1 " + CookingSessionLogic.clock(running!!.value.remaining(now)),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (done) colors.onError else colors.inverseOnSurface
                        )
                    }
                }
                Box(
                    modifier = Modifier.size(32.dp).clip(CircleShape).background(colors.inverseOnSurface.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "\u2303", style = MaterialTheme.typography.titleSmall)
                }
            }
            LinearProgressIndicator(
                progress = { (session.current + 1).toFloat() / session.steps.size },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = colors.inversePrimary,
                trackColor = colors.inverseOnSurface.copy(alpha = 0.12f)
            )
        }
    }
}
