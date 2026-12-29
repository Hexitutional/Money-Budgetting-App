package com.example.budget.domain.dates

import java.time.LocalDate
import java.time.Year
import java.time.YearMonth

/** A half-open date range covering `[start, endExclusive)`. */
data class DateRange(
    val start: LocalDate,
    val endExclusive: LocalDate,
)

/** Returns the range covering the single [date]. */
fun dayRange(date: LocalDate): DateRange = DateRange(start = date, endExclusive = date.plusDays(1))

/** Returns the range covering every day of [month]. */
fun monthRange(month: YearMonth): DateRange =
    DateRange(start = month.atDay(1), endExclusive = month.plusMonths(1).atDay(1))

/** Returns the range covering every day of [year]. */
fun yearRange(year: Year): DateRange =
    DateRange(start = year.atDay(1), endExclusive = year.plusYears(1).atDay(1))
