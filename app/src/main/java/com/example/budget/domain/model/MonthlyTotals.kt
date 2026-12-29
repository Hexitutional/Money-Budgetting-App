package com.example.budget.domain.model

import java.time.YearMonth

/** Aggregated income and expense totals in minor units for a calendar month. */
data class MonthlyTotals(
    val yearMonth: YearMonth,
    val incomeMinor: Long,
    val expensesMinor: Long,
) {
    /** Net balance for the month: income minus expenses. */
    val netMinor: Long
        get() = incomeMinor - expensesMinor
}
