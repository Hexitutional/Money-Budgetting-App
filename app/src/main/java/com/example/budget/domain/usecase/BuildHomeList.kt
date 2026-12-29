package com.example.budget.domain.usecase

import com.example.budget.domain.model.DailyTotals
import com.example.budget.domain.model.HomeListItem
import com.example.budget.domain.model.TransactionWithCategory

/**
 * Builds the Home list from month entries and per-day SQL totals.
 *
 * Entries keep the repository order (newest date first, newest created first within a day).
 * Each distinct date gets one [HomeListItem.DayHeader] followed by that day's entries. Days with
 * no entries are ignored even if present in [dailyTotals].
 */
fun buildHomeList(
    entries: List<TransactionWithCategory>,
    dailyTotals: List<DailyTotals>,
): List<HomeListItem> {
    if (entries.isEmpty()) return emptyList()
    val totalsByDate = dailyTotals.associateBy { it.date }
    val items = mutableListOf<HomeListItem>()
    for ((date, dayEntries) in entries.groupBy { it.transaction.date }) {
        val totals = totalsByDate[date]
        items += HomeListItem.DayHeader(
            date = date,
            expensesMinor = totals?.expensesMinor ?: 0L,
            incomeMinor = totals?.incomeMinor ?: 0L,
        )
        dayEntries.forEach { items += HomeListItem.Entry(it) }
    }
    return items
}
