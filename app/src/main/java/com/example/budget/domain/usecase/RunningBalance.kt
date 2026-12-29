package com.example.budget.domain.usecase

import com.example.budget.domain.model.MonthBalance
import com.example.budget.domain.model.MonthlyTotals

/**
 * Computes the running total balance at the end of each month.
 *
 * [monthlyTotals] may arrive in any order; the running balance accumulates from the earliest
 * month and the result is returned newest month first.
 */
fun computeRunningBalances(monthlyTotals: List<MonthlyTotals>): List<MonthBalance> {
    if (monthlyTotals.isEmpty()) return emptyList()
    val ascending = monthlyTotals.sortedBy { it.yearMonth }
    var running = 0L
    val balances = ArrayList<MonthBalance>(ascending.size)
    for (totals in ascending) {
        val net = totals.incomeMinor - totals.expensesMinor
        running += net
        balances += MonthBalance(
            yearMonth = totals.yearMonth,
            incomeMinor = totals.incomeMinor,
            expensesMinor = totals.expensesMinor,
            netMinor = net,
            runningBalanceMinor = running,
        )
    }
    return balances.reversed()
}
