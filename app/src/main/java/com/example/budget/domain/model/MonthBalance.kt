package com.example.budget.domain.model

import java.time.YearMonth

/** One month in the Balance history with its net and the running balance at month end. */
data class MonthBalance(
    val yearMonth: YearMonth,
    val incomeMinor: Long,
    val expensesMinor: Long,
    val netMinor: Long,
    val runningBalanceMinor: Long,
)
