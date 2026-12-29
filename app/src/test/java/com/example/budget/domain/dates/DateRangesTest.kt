package com.example.budget.domain.dates

import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class DateRangesTest {
    @Test
    fun dayRange_coversOnlyThatDay() {
        val range = dayRange(LocalDate.of(2026, 12, 29))
        assertEquals(LocalDate.of(2026, 12, 29), range.start)
        assertEquals(LocalDate.of(2026, 12, 30), range.endExclusive)
    }

    @Test
    fun dayRange_crossesYearBoundary() {
        val range = dayRange(LocalDate.of(2026, 12, 31))
        assertEquals(LocalDate.of(2026, 12, 31), range.start)
        assertEquals(LocalDate.of(2027, 1, 1), range.endExclusive)
    }

    @Test
    fun monthRange_coversWholeMonth() {
        val range = monthRange(YearMonth.of(2026, 12))
        assertEquals(LocalDate.of(2026, 12, 1), range.start)
        assertEquals(LocalDate.of(2027, 1, 1), range.endExclusive)
    }

    @Test
    fun monthRange_leapFebruaryHas29Days() {
        val february = YearMonth.of(2024, 2)
        val range = monthRange(february)
        assertEquals(LocalDate.of(2024, 2, 1), range.start)
        assertEquals(LocalDate.of(2024, 3, 1), range.endExclusive)
        assertEquals(29, range.endExclusive.toEpochDay() - range.start.toEpochDay())
    }

    @Test
    fun monthRange_nonLeapFebruaryHas28Days() {
        val range = monthRange(YearMonth.of(2026, 2))
        assertEquals(LocalDate.of(2026, 2, 1), range.start)
        assertEquals(LocalDate.of(2026, 3, 1), range.endExclusive)
        assertEquals(28, range.endExclusive.toEpochDay() - range.start.toEpochDay())
    }

    @Test
    fun yearRange_coversWholeYear() {
        val range = yearRange(Year.of(2024))
        assertEquals(LocalDate.of(2024, 1, 1), range.start)
        assertEquals(LocalDate.of(2025, 1, 1), range.endExclusive)
        assertEquals(366, range.endExclusive.toEpochDay() - range.start.toEpochDay())
    }

    @Test
    fun yearRange_nonLeapYearHas365Days() {
        val range = yearRange(Year.of(2026))
        assertEquals(365, range.endExclusive.toEpochDay() - range.start.toEpochDay())
    }
}
