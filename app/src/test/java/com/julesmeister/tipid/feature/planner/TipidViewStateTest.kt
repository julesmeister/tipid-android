package com.julesmeister.tipid.feature.planner

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TipidViewStateTest {
    private val today = LocalDate.of(2026, 12, 1)

    @Test fun noSavedDateOpensToday() {
        assertEquals(today, TipidViewState.resolveDate(null, null, today, keepOld = false))
    }

    @Test fun sameDayRestoresTheSavedDate() {
        val saved = today.plusDays(9)
        assertEquals(saved, TipidViewState.resolveDate(saved, today, today, keepOld = false))
    }

    @Test fun laterDayResetsToToday() {
        val saved = today.minusDays(20)
        assertEquals(today, TipidViewState.resolveDate(saved, today.minusDays(1), today, keepOld = false))
    }

    @Test fun keepOldAlwaysRestores() {
        val saved = today.minusDays(20)
        assertEquals(saved, TipidViewState.resolveDate(saved, today.minusDays(1), today, keepOld = true))
    }
}
