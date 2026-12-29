package com.example.budget.domain.usecase

import com.example.budget.domain.model.MonthlyTotals
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RunningBalanceTest {
    private fun totals(year: Int, month: Int, income: Long, expenses: Long) =
        MonthlyTotals(YearMonth.of(year, month), income, expenses)

    @Test
    fun emptyHistory_returnsEmptyList() {
        assertTrue(computeRunningBalances(emptyList()).isEmpty())
    }

    @Test
    fun singleMonth_runningBalanceEqualsNet() {
        val result = computeRunningBalances(listOf(totals(2026, 12, 18600, 1920)))

        assertEquals(1, result.size)
        val month = result.single()
        assertEquals(YearMonth.of(2026, 12), month.yearMonth)
        assertEquals(18600L, month.incomeMinor)
        assertEquals(1920L, month.expensesMinor)
        assertEquals(16680L, month.netMinor)
        assertEquals(16680L, month.runningBalanceMinor)
    }

    @Test
    fun runningBalance_accumulatesFromEarliestMonth_newestFirstResult() {
        // Input is newest first, as the SQL query returns it.
        val history = listOf(
            totals(2026, 12, 5000, 3000), // net +2000
            totals(2026, 11, 1000, 1500), // net -500
            totals(2026, 10, 4000, 1000), // net +3000
        )

        val result = computeRunningBalances(history)

        assertEquals(
            listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11), YearMonth.of(2026, 10)),
            result.map { it.yearMonth },
        )
        // End of Oct: 3000; end of Nov: 2500; end of Dec: 4500
        assertEquals(4500L, result[0].runningBalanceMinor)
        assertEquals(2500L, result[1].runningBalanceMinor)
        assertEquals(3000L, result[2].runningBalanceMinor)
        assertEquals(2000L, result[0].netMinor)
        assertEquals(-500L, result[1].netMinor)
        assertEquals(3000L, result[2].netMinor)
    }

    @Test
    fun runningBalance_canGoNegativeAndRecover() {
        val history = listOf(
            totals(2026, 3, 1000, 500), // net +500 -> running -500 + 500 = 0
            totals(2026, 2, 0, 500),    // net -500 -> running -500
        )

        val result = computeRunningBalances(history)

        assertEquals(0L, result[0].runningBalanceMinor)
        assertEquals(-500L, result[1].runningBalanceMinor)
    }

    @Test
    fun unsortedInput_isStillAccumulatedByMonth() {
        val history = listOf(
            totals(2026, 1, 1000, 0),
            totals(2026, 3, 0, 400),
            totals(2026, 2, 2000, 0),
        )

        val result = computeRunningBalances(history)

        assertEquals(
            listOf(YearMonth.of(2026, 3), YearMonth.of(2026, 2), YearMonth.of(2026, 1)),
            result.map { it.yearMonth },
        )
        assertEquals(2600L, result[0].runningBalanceMinor)
        assertEquals(3000L, result[1].runningBalanceMinor)
        assertEquals(1000L, result[2].runningBalanceMinor)
    }
}
