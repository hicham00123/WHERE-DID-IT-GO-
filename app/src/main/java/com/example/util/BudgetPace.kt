package com.example.util

import kotlin.math.max

data class BudgetPace(
    val remaining: Double,
    val daysLeft: Long,
    val dailyAllowance: Double,
    val expectedSpend: Double,
    val spent: Double
) {
    val overBudget: Boolean get() = remaining < -0.005
    val abovePace: Boolean get() = spent > expectedSpend + 0.005

    companion object {
        fun calculate(budget: Double, spent: Double, start: Long, end: Long, today: Long): BudgetPace? {
            if (!budget.isFinite() || budget <= 0 || !spent.isFinite() || spent < 0 ||
                end < start || today !in start..end) return null
            val totalDays = end - start + 1
            val daysLeft = end - today + 1
            val remaining = budget - spent
            return BudgetPace(remaining, daysLeft, max(0.0, remaining) / daysLeft,
                budget * (today - start + 1).toDouble() / totalDays, spent)
        }
    }
}
