package com.julesmeister.tipid.feature.notifications

import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.feature.profile.TipidUserPreferences
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal enum class ReminderKind(val notificationId: Int) { TODAY(4101), SOON(4102), MEALS(4103) }

internal data class ReminderMessage(val kind: ReminderKind, val title: String, val text: String)

/** Decides which reminders to show, from the Preferences switches and current data. */
internal object ReminderPlanner {
    fun plan(prefs: TipidUserPreferences, items: List<PantryItem>, meals: List<MealPlan>, today: LocalDate): List<ReminderMessage> {
        val out = mutableListOf<ReminderMessage>()
        val stocked = items.filter { it.quantity > 0.0 && it.expiryDate != null }
        if (prefs.notifyExpiringToday) {
            val due = stocked.filter { it.expiryDate == today }
            if (due.isNotEmpty()) {
                val title = if (due.size == 1) due[0].name + " expires today" else due.size.toString() + " items expire today"
                out.add(ReminderMessage(ReminderKind.TODAY, title, names(due)))
            }
        }
        if (prefs.notifyExpiringSoon) {
            val last = today.plusDays(prefs.leadDays.toLong())
            val soon = stocked.filter { item ->
                val day = item.expiryDate ?: return@filter false
                day.isAfter(today) && !day.isAfter(last)
            }.sortedBy { it.expiryDate }
            if (soon.isNotEmpty()) {
                val unit = if (prefs.leadDays == 1) " day" else " days"
                val title = if (soon.size == 1) {
                    val days = ChronoUnit.DAYS.between(today, soon[0].expiryDate ?: today).toInt()
                    soon[0].name + " expires in " + days + (if (days == 1) " day" else " days")
                } else {
                    soon.size.toString() + " items expire within " + prefs.leadDays + unit
                }
                out.add(ReminderMessage(ReminderKind.SOON, title, names(soon)))
            }
        }
        if (prefs.notifyMeals) {
            val planned = meals.filter { it.date == today }.sortedBy { it.slot.ordinal }
            if (planned.isNotEmpty()) {
                val title = if (planned.size == 1) "1 meal planned today" else planned.size.toString() + " meals planned today"
                val text = planned.joinToString(", ") { slotLabel(it) + ": " + it.title }
                out.add(ReminderMessage(ReminderKind.MEALS, title, text))
            }
        }
        return out
    }

    private fun slotLabel(meal: MealPlan): String =
        meal.slot.name.lowercase().replaceFirstChar { it.uppercase() }

    private fun names(items: List<PantryItem>): String {
        val shown = items.take(3).joinToString(", ") { it.name }
        val more = items.size - 3
        return if (more > 0) shown + " and " + more + " more" else shown
    }
}
