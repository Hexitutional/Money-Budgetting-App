package com.example.budget.domain.usecase

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildMonthGridTest {
    @Test
    fun december2026_mondayStart_hasOneLeadingBlank() {
        val cells = buildMonthCells(YearMonth.of(2026, 12), DayOfWeek.MONDAY)
        assertEquals(1 + 31, cells.size)
        assertNull(cells[0])
        assertEquals(LocalDate.of(2026, 12, 1), cells[1])
        assertEquals(LocalDate.of(2026, 12, 31), cells.last())
    }

    @Test
    fun december2026_sundayStart_hasTwoLeadingBlanks() {
        val cells = buildMonthCells(YearMonth.of(2026, 12), DayOfWeek.SUNDAY)
        assertEquals(2 + 31, cells.size)
        assertNull(cells[0])
        assertNull(cells[1])
        assertEquals(LocalDate.of(2026, 12, 1), cells[2])
    }

    @Test
    fun leapFebruary2024_has29DaysAligned() {
        val cells = buildMonthCells(YearMonth.of(2024, 2), DayOfWeek.MONDAY)
        assertEquals(3, cells.indexOf(LocalDate.of(2024, 2, 1)))
        assertEquals(29, cells.filterNotNull().size)
        assertEquals(LocalDate.of(2024, 2, 29), cells.last())
    }

    @Test
    fun monthStartingOnFirstColumn_hasNoLeadingBlanks() {
        val cells = buildMonthCells(YearMonth.of(2026, 6), DayOfWeek.MONDAY)
        assertEquals(LocalDate.of(2026, 6, 1), cells.first())
        assertTrue(cells.none { it == null })
        assertEquals(30, cells.size)
    }
}
