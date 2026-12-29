package com.example.budget.domain.model

import java.time.LocalDate

/** Aggregated income and expense totals in minor units for a single day. */
data class DailyTotals(
    val date: LocalDate,
    val expensesMinor: Long,
    val incomeMinor: Long,
)
