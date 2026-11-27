package com.julesmeister.tipid.domain.repository

import com.julesmeister.tipid.feature.planner.CalendarViewMode
import com.julesmeister.tipid.feature.planner.visibleRange
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MealPlanRangeTest {

    private val friday =
        LocalDate.of(2026, 11, 27)

    @Test
    fun dayAndWeekObserveTheVisibleMondayToSundayRange() {
        val expectedStart =
            LocalDate.of(2026, 11, 23)

        val expectedEnd =
            LocalDate.of(2026, 11, 29)

        val day =
            visibleRange(
                selectedDate = friday,
                viewMode = CalendarViewMode.DAY
            )

        val week =
            visibleRange(
                selectedDate = friday,
                viewMode = CalendarViewMode.WEEK
            )

        assertEquals(expectedStart, day.start)
        assertEquals(expectedEnd, day.endInclusive)
        assertEquals(day, week)
    }

    @Test
    fun monthObservesTheFullDisplayedGrid() {
        val range =
            visibleRange(
                selectedDate = friday,
                viewMode = CalendarViewMode.MONTH
            )

        assertEquals(
            LocalDate.of(2026, 10, 26),
            range.start
        )

        assertEquals(
            LocalDate.of(2026, 12, 6),
            range.endInclusive
        )
    }

    @Test
    fun invalidRangeIsRejected() {
        assertThrows(
            IllegalArgumentException::class.java
        ) {
            MealPlanRange(
                start = friday,
                endInclusive = friday.minusDays(1)
            )
        }
    }
}
