package com.julesmeister.tipid.feature.planner

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class CalendarViewMode(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month")
}

enum class CalendarMealSlot(val label: String, val hint: String) {
    BREAKFAST("Breakfast", "Something light to start the day"),
    LUNCH("Lunch", "A midday plate"),
    SNACK("Snack", "A small bite in between"),
    DINNER("Dinner", "Wind down with a proper meal")
}

data class CalendarPlannedMeal(
    val id: String,
    val date: LocalDate,
    val slot: CalendarMealSlot,
    val title: String,
    val servings: Int,
    val note: String?,
    val createdAt: Instant = Instant.EPOCH,
    val recipeId: String? = null,
    val pantryCoverageAtPlanning: Int? = null,
    val missingIngredientCountAtPlanning: Int? = null,
    val liveReadiness: CalendarLiveReadiness? = null
)

data class CalendarDayCell(
    val date: LocalDate,
    val inCurrentMonth: Boolean
)

/** Pure, testable calendar rules. Weeks start on Monday. */
object CalendarLogic {

    const val MAX_TITLE_LENGTH = 60
    const val MIN_SERVINGS = 1
    const val MAX_SERVINGS = 12

    private val locale: Locale = Locale.US

    fun weekStart(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun weekDays(date: LocalDate): List<LocalDate> {
        val start = weekStart(date)
        return (0L until 7L).map { start.plusDays(it) }
    }

    fun monthGrid(month: YearMonth): List<CalendarDayCell> {
        val start = weekStart(month.atDay(1))
        return (0L until 42L).map { offset ->
            val date = start.plusDays(offset)
            CalendarDayCell(date, YearMonth.from(date) == month)
        }
    }

    /** Month rows, dropping any trailing week that holds no day of the month. */
    fun monthWeeks(month: YearMonth): List<List<CalendarDayCell>> =
        monthGrid(month).chunked(7).filter { week -> week.any { it.inCurrentMonth } }

    fun shift(date: LocalDate, mode: CalendarViewMode, steps: Long): LocalDate =
        when (mode) {
            CalendarViewMode.DAY -> date.plusDays(steps)
            CalendarViewMode.WEEK -> date.plusWeeks(steps)
            CalendarViewMode.MONTH -> date.plusMonths(steps)
        }

    fun direction(from: LocalDate, to: LocalDate): Int =
        to.compareTo(from).coerceIn(-1, 1)

    fun weekdayShort(date: LocalDate): String =
        date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).uppercase(locale)

    fun weekdayHeaders(): List<String> =
        (0L until 7L).map {
            DayOfWeek.MONDAY.plus(it).getDisplayName(TextStyle.SHORT, locale).take(2).uppercase(locale)
        }

    fun monthTitle(month: YearMonth): String =
        month.month.getDisplayName(TextStyle.FULL, locale) + " " + month.year

    fun dateLine(date: LocalDate): String =
        date.dayOfWeek.getDisplayName(TextStyle.FULL, locale) + ", " +
            date.dayOfMonth + " " + date.month.getDisplayName(TextStyle.FULL, locale)

    fun relativeDayTitle(date: LocalDate, today: LocalDate): String =
        when (ChronoUnit.DAYS.between(today, date)) {
            0L -> "Today"
            1L -> "Tomorrow"
            -1L -> "Yesterday"
            else -> date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
        }

    fun weekRangeLabel(date: LocalDate): String {
        val start = weekStart(date)
        val end = start.plusDays(6)
        val startMonth = start.month.getDisplayName(TextStyle.SHORT, locale)
        val endMonth = end.month.getDisplayName(TextStyle.SHORT, locale)
        return if (start.month == end.month) {
            "${start.dayOfMonth} \u2013 ${end.dayOfMonth} $endMonth"
        } else {
            "${start.dayOfMonth} $startMonth \u2013 ${end.dayOfMonth} $endMonth"
        }
    }

    fun rangeTitle(date: LocalDate, mode: CalendarViewMode): String =
        when (mode) {
            CalendarViewMode.DAY -> "${date.dayOfMonth} " + date.month.getDisplayName(TextStyle.FULL, locale)
            CalendarViewMode.WEEK -> weekRangeLabel(date)
            CalendarViewMode.MONTH -> monthTitle(YearMonth.from(date))
        }

    fun mealsOn(meals: List<CalendarPlannedMeal>, date: LocalDate): List<CalendarPlannedMeal> =
        meals.filter { it.date == date }
            .sortedWith(compareBy<CalendarPlannedMeal> { it.slot.ordinal }.thenBy { it.title.lowercase(locale) })

    fun mealCount(meals: List<CalendarPlannedMeal>, date: LocalDate): Int =
        meals.count { it.date == date }

    fun filledSlots(meals: List<CalendarPlannedMeal>, date: LocalDate): Int =
        meals.filter { it.date == date }.map { it.slot }.distinct().size

    fun coverage(meals: List<CalendarPlannedMeal>, date: LocalDate): Float =
        filledSlots(meals, date).toFloat() / CalendarMealSlot.entries.size

    fun plannedInWeek(meals: List<CalendarPlannedMeal>, date: LocalDate): Int {
        val days = weekDays(date).toSet()
        return meals.count { it.date in days }
    }

    fun coverageLabel(filled: Int): String {
        val total = CalendarMealSlot.entries.size
        return when {
            filled <= 0 -> "Nothing planned yet"
            filled >= total -> "Every meal planned"
            else -> "$filled of $total meals planned"
        }
    }

    fun validateTitle(title: String): String? {
        val trimmed = title.trim()
        return when {
            trimmed.isEmpty() -> "Give the meal a name."
            trimmed.length > MAX_TITLE_LENGTH -> "Keep the name under $MAX_TITLE_LENGTH characters."
            else -> null
        }
    }

    fun clampServings(value: Int): Int = value.coerceIn(MIN_SERVINGS, MAX_SERVINGS)

    fun mealMetadata(meal: CalendarPlannedMeal): String {
        val servings = if (meal.servings == 1) "1 serving" else "${meal.servings} servings"
        val note = meal.note?.trim().orEmpty()
        return if (note.isEmpty()) servings else "$servings \u00B7 $note"
    }
}
