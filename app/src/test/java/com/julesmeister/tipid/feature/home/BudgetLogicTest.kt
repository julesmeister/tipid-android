package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.data.local.purchase.PurchaseSpendRow
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetLogicTest {
    private fun row(month: Int, dayOfMonth: Int, amount: Double) =
        PurchaseSpendRow(LocalDate.of(2026, month, dayOfMonth).toEpochDay(), amount)

    private val wednesday = LocalDate.of(2026, 11, 25)

    @Test
    fun weekStartIsTheMonday() {
        val monday = LocalDate.of(2026, 11, 23)
        assertEquals(monday, BudgetLogic.weekStart(wednesday))
        assertEquals(monday, BudgetLogic.weekStart(monday))
        assertEquals(monday, BudgetLogic.weekStart(LocalDate.of(2026, 11, 29)))
    }

    @Test
    fun onlyThisWeeksPurchasesCount() {
        val rows = listOf(row(11, 22, 500.0), row(11, 23, 300.0), row(11, 29, 200.0), row(11, 30, 900.0))
        val summary = BudgetLogic.summarize(rows, 2500, wednesday)
        assertEquals(500.0, summary.spent, 0.001)
        assertEquals(2, summary.purchaseCount)
        assertEquals(2000.0, summary.remaining, 0.001)
        assertEquals(0.2f, summary.share, 0.001f)
        assertFalse(summary.isOver)
    }

    @Test
    fun daysLeftIncludesToday() {
        assertEquals(7, BudgetLogic.summarize(emptyList(), 1000, LocalDate.of(2026, 11, 23)).daysLeft)
        assertEquals(5, BudgetLogic.summarize(emptyList(), 1000, wednesday).daysLeft)
        assertEquals(1, BudgetLogic.summarize(emptyList(), 1000, LocalDate.of(2026, 11, 29)).daysLeft)
    }

    @Test
    fun dailyAllowanceSplitsWhatIsLeft() {
        val summary = BudgetLogic.summarize(listOf(row(11, 24, 400.0)), 2500, wednesday)
        assertEquals(420.0, summary.dailyAllowance ?: -1.0, 0.001)
    }

    @Test
    fun overBudgetHasNoAllowance() {
        val summary = BudgetLogic.summarize(listOf(row(11, 24, 3000.0)), 2500, wednesday)
        assertTrue(summary.isOver)
        assertEquals(500.0, summary.overBy, 0.001)
        assertEquals(1f, summary.share, 0.001f)
        assertNull(summary.dailyAllowance)
    }

    @Test
    fun noBudgetMeansNoShareOrOverspend() {
        val summary = BudgetLogic.summarize(listOf(row(11, 24, 300.0)), 0, wednesday)
        assertEquals(300.0, summary.spent, 0.001)
        assertEquals(0f, summary.share, 0.001f)
        assertFalse(summary.isOver)
        assertNull(summary.dailyAllowance)
    }
}
