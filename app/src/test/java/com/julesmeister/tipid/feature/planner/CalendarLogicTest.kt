package com.julesmeister.tipid.feature.planner

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarLogicTest {

    private val friday = LocalDate.of(2026, 11, 27)

    private fun meal(id: String, date: LocalDate, slot: CalendarMealSlot) =
        CalendarPlannedMeal(id, date, slot, id, 2, null)

    @Test
    fun weekStartsOnMonday() {
        assertEquals(LocalDate.of(2026, 11, 23), CalendarLogic.weekStart(friday))
        assertEquals(7, CalendarLogic.weekDays(friday).size)
        assertEquals(LocalDate.of(2026, 11, 29), CalendarLogic.weekDays(friday).last())
    }

    @Test
    fun monthGridCoversWholeWeeks() {
        val grid = CalendarLogic.monthGrid(YearMonth.of(2026, 11))
        assertEquals(42, grid.size)
        assertEquals(LocalDate.of(2026, 10, 26), grid.first().date)
        assertFalse(grid.first().inCurrentMonth)
        assertEquals(30, grid.count { it.inCurrentMonth })
        val weeks = CalendarLogic.monthWeeks(YearMonth.of(2026, 11))
        assertEquals(6, weeks.size)
        assertTrue(weeks.all { week -> week.any { it.inCurrentMonth } })
    }

    @Test
    fun shiftMovesByMode() {
        assertEquals(friday.plusDays(1), CalendarLogic.shift(friday, CalendarViewMode.DAY, 1))
        assertEquals(friday.minusWeeks(1), CalendarLogic.shift(friday, CalendarViewMode.WEEK, -1))
        assertEquals(LocalDate.of(2026, 12, 27), CalendarLogic.shift(friday, CalendarViewMode.MONTH, 1))
    }

    @Test
    fun labelsAreReadable() {
        assertEquals("23 \u2013 29 Nov", CalendarLogic.weekRangeLabel(friday))
        assertEquals("30 Nov \u2013 6 Dec", CalendarLogic.weekRangeLabel(LocalDate.of(2026, 12, 1)))
        assertEquals("November 2026", CalendarLogic.monthTitle(YearMonth.of(2026, 11)))
        assertEquals("Friday, 27 November", CalendarLogic.dateLine(friday))
        assertEquals("Today", CalendarLogic.relativeDayTitle(friday, friday))
        assertEquals("Tomorrow", CalendarLogic.relativeDayTitle(friday.plusDays(1), friday))
        assertEquals("Yesterday", CalendarLogic.relativeDayTitle(friday.minusDays(1), friday))
        assertEquals("Monday", CalendarLogic.relativeDayTitle(LocalDate.of(2026, 11, 30), friday))
        assertEquals(listOf("MO", "TU", "WE", "TH", "FR", "SA", "SU"), CalendarLogic.weekdayHeaders())
    }

    @Test
    fun coverageCountsDistinctSlots() {
        val meals = listOf(
            meal("a", friday, CalendarMealSlot.DINNER),
            meal("b", friday, CalendarMealSlot.DINNER),
            meal("c", friday, CalendarMealSlot.BREAKFAST),
            meal("d", friday.plusDays(1), CalendarMealSlot.LUNCH)
        )
        assertEquals(2, CalendarLogic.filledSlots(meals, friday))
        assertEquals(0.5f, CalendarLogic.coverage(meals, friday), 0.0001f)
        assertEquals(3, CalendarLogic.mealCount(meals, friday))
        assertEquals(4, CalendarLogic.plannedInWeek(meals, friday))
        assertEquals(listOf("c", "a", "b"), CalendarLogic.mealsOn(meals, friday).map { it.id })
        assertEquals("Nothing planned yet", CalendarLogic.coverageLabel(0))
        assertEquals("2 of 4 meals planned", CalendarLogic.coverageLabel(2))
        assertEquals("Every meal planned", CalendarLogic.coverageLabel(4))
    }

    @Test
    fun validationServingsAndDirection() {
        assertEquals("Give the meal a name.", CalendarLogic.validateTitle("  "))
        assertNull(CalendarLogic.validateTitle("Chicken adobo"))
        assertEquals(1, CalendarLogic.clampServings(0))
        assertEquals(12, CalendarLogic.clampServings(40))
        assertEquals(
            "2 servings \u00B7 extra rice",
            CalendarLogic.mealMetadata(CalendarPlannedMeal("x", friday, CalendarMealSlot.LUNCH, "Adobo", 2, " extra rice "))
        )
        assertEquals(1, CalendarLogic.direction(friday, friday.plusDays(5)))
        assertEquals(-1, CalendarLogic.direction(friday, friday.minusDays(5)))
        assertEquals(0, CalendarLogic.direction(friday, friday))
    }
}
