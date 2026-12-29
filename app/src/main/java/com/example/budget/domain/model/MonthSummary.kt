package com.example.budget.domain.model

/** Aggregated income and expense totals in minor units for a period. */
data class MonthSummary(
    val incomeMinor: Long,
    val expensesMinor: Long,
) {
    /** Net balance for the period: income minus expenses. */
    val netMinor: Long
        get() = incomeMinor - expensesMinor
}
