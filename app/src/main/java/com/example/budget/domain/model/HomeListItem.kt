package com.example.budget.domain.model

import java.time.LocalDate

/** A row in the Home list: either a day header or an entry underneath it. */
sealed interface HomeListItem {
    /** Header for [date] carrying the day's aggregated totals from SQL. */
    data class DayHeader(
        val date: LocalDate,
        val expensesMinor: Long,
        val incomeMinor: Long,
    ) : HomeListItem

    /** A single transaction row joined with its category. */
    data class Entry(
        val transaction: TransactionWithCategory,
    ) : HomeListItem
}
