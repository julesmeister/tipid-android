package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.data.local.purchase.PurchaseSpendRow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class WeeklyBudgetSummary(
    val budget: Int,
    val spent: Double,
    val remaining: Double,
    val overBy: Double,
    val share: Float,
    val daysLeft: Int,
    val dailyAllowance: Double?,
    val purchaseCount: Int,
    val weekStart: LocalDate,
    val weekEnd: LocalDate
) {
    val isOver: Boolean get() = overBy > 0.0
}

/** Monday-to-Sunday budget maths. Pure, so it is unit tested. */
object BudgetLogic {
    fun weekStart(today: LocalDate): LocalDate =
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun summarize(
        rows: List<PurchaseSpendRow>,
        budget: Int,
        today: LocalDate
    ): WeeklyBudgetSummary {
        val start = weekStart(today)
        val end = start.plusDays(6)
        val inWeek = rows.filter { it.day in start.toEpochDay()..end.toEpochDay() }
        val spent = inWeek.sumOf { it.amount }
        val remaining = (budget - spent).coerceAtLeast(0.0)
        val overBy = if (budget > 0) (spent - budget).coerceAtLeast(0.0) else 0.0
        val daysLeft = 7 - (today.dayOfWeek.value - 1)
        val share = if (budget <= 0) 0f else (spent / budget).toFloat().coerceIn(0f, 1f)
        val allowance = if (budget > 0 && overBy == 0.0) remaining / daysLeft else null
        return WeeklyBudgetSummary(
            budget = budget,
            spent = spent,
            remaining = remaining,
            overBy = overBy,
            share = share,
            daysLeft = daysLeft,
            dailyAllowance = allowance,
            purchaseCount = inWeek.size,
            weekStart = start,
            weekEnd = end
        )
    }
}
