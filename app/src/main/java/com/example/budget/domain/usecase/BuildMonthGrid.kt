package com.example.budget.domain.usecase

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * Builds the calendar cells for [month] whose first column is [firstDayOfWeek].
 *
 * Leading `null` cells align the first day with its weekday column; every following cell is a
 * date in the month. Trailing padding is left to the caller.
 */
fun buildMonthCells(month: YearMonth, firstDayOfWeek: DayOfWeek): List<LocalDate?> {
    val offset = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    return List(offset) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
}
