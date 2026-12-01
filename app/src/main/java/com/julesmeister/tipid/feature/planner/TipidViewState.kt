package com.julesmeister.tipid.feature.planner

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

internal data class SavedCalendarView(val date: LocalDate, val mode: CalendarViewMode)
internal data class SavedGroceryView(val showWeek: Boolean, val weekStart: LocalDate)

/** Remembers the Calendar and Next Grocery views across relaunches, in small SharedPreferences. */
internal object TipidViewState {
    private const val FILE = "tipid_view_state"
    /** false: a saved date is used only on the day it was saved. true: always restore it. */
    const val KEEP_OLD_DATES = false

    internal fun resolveDate(saved: LocalDate?, savedOn: LocalDate?, today: LocalDate, keepOld: Boolean = KEEP_OLD_DATES): LocalDate {
        if (saved == null) return today
        return if (keepOld || savedOn == today) saved else today
    }

    private fun prefs(context: Context): SharedPreferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private fun readDate(p: SharedPreferences, key: String): LocalDate? {
        val value = p.getLong(key, Long.MIN_VALUE)
        return if (value == Long.MIN_VALUE) null else LocalDate.ofEpochDay(value)
    }

    fun loadCalendar(context: Context, today: LocalDate): SavedCalendarView {
        val p = prefs(context)
        val mode = runCatching { CalendarViewMode.valueOf(p.getString("calendar_mode", "") ?: "") }.getOrDefault(CalendarViewMode.DAY)
        return SavedCalendarView(resolveDate(readDate(p, "calendar_date"), readDate(p, "calendar_saved_on"), today), mode)
    }

    fun saveCalendar(context: Context, date: LocalDate, mode: CalendarViewMode, today: LocalDate) {
        prefs(context).edit().putLong("calendar_date", date.toEpochDay()).putLong("calendar_saved_on", today.toEpochDay())
            .putString("calendar_mode", mode.name).apply()
    }

    fun loadGrocery(context: Context, today: LocalDate): SavedGroceryView {
        val p = prefs(context)
        val week = resolveDate(readDate(p, "grocery_week_start"), readDate(p, "grocery_week_saved_on"), today)
        return SavedGroceryView(p.getBoolean("grocery_show_week", false), CalendarLogic.weekStart(week))
    }

    fun saveGroceryWeek(context: Context, weekStart: LocalDate, today: LocalDate) {
        prefs(context).edit().putLong("grocery_week_start", weekStart.toEpochDay()).putLong("grocery_week_saved_on", today.toEpochDay()).apply()
    }

    fun saveGroceryShowWeek(context: Context, showWeek: Boolean) {
        prefs(context).edit().putBoolean("grocery_show_week", showWeek).apply()
    }

    fun loadFlowMealFraction(context: Context): Float = prefs(context).getFloat("flow_meal_fraction", 0.44f).coerceIn(0.32f, 0.58f)

    fun saveFlowMealFraction(context: Context, value: Float) {
        prefs(context).edit().putFloat("flow_meal_fraction", value).apply()
    }
}
