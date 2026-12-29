package com.example.budget.domain.usecase

import com.example.budget.domain.model.Category
import com.example.budget.domain.model.DailyTotals
import com.example.budget.domain.model.HomeListItem
import com.example.budget.domain.model.Transaction
import com.example.budget.domain.model.TransactionType
import com.example.budget.domain.model.TransactionWithCategory
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildHomeListTest {
    private val food = Category(
        id = 1,
        name = "Food",
        type = TransactionType.EXPENSE,
        iconKey = "food",
        colorArgb = 0xFFFF6F61.toInt(),
        isPreset = true,
        sortOrder = 0,
        isArchived = false,
    )

    private fun entry(id: Long, date: LocalDate, amountMinor: Long = 100) = TransactionWithCategory(
        transaction = Transaction(
            id = id,
            type = TransactionType.EXPENSE,
            amountMinor = amountMinor,
            categoryId = food.id,
            note = "",
            date = date,
            createdAtMillis = id,
        ),
        category = food,
    )

    @Test
    fun emptyEntries_returnsEmptyList() {
        assertTrue(
            buildHomeList(
                entries = emptyList(),
                dailyTotals = listOf(DailyTotals(LocalDate.of(2026, 12, 29), 100, 0)),
            ).isEmpty(),
        )
    }

    @Test
    fun groupsEntriesUnderDayHeaders_preservingOrder() {
        val dec29 = LocalDate.of(2026, 12, 29)
        val dec27 = LocalDate.of(2026, 12, 27)
        val entries = listOf(entry(3, dec29), entry(2, dec29), entry(1, dec27))

        val result = buildHomeList(entries, dailyTotals = emptyList())

        assertEquals(5, result.size)
        assertEquals(HomeListItem.DayHeader(dec29, 0, 0), result[0])
        assertEquals(HomeListItem.Entry(entries[0]), result[1])
        assertEquals(HomeListItem.Entry(entries[1]), result[2])
        assertEquals(HomeListItem.DayHeader(dec27, 0, 0), result[3])
        assertEquals(HomeListItem.Entry(entries[2]), result[4])
    }

    @Test
    fun dayHeader_usesSqlTotalsForThatDate() {
        val dec29 = LocalDate.of(2026, 12, 29)
        val dec27 = LocalDate.of(2026, 12, 27)
        val entries = listOf(entry(2, dec29), entry(1, dec27))
        val totals = listOf(
            DailyTotals(date = dec29, expensesMinor = 1500, incomeMinor = 18600),
            DailyTotals(date = dec27, expensesMinor = 420, incomeMinor = 0),
        )

        val result = buildHomeList(entries, totals)

        assertEquals(HomeListItem.DayHeader(dec29, 1500, 18600), result[0])
        assertEquals(HomeListItem.DayHeader(dec27, 420, 0), result[2])
    }

    @Test
    fun daysWithoutEntries_areNotShown() {
        val dec29 = LocalDate.of(2026, 12, 29)
        val result = buildHomeList(
            entries = listOf(entry(1, dec29)),
            dailyTotals = listOf(
                DailyTotals(date = dec29, expensesMinor = 100, incomeMinor = 0),
                DailyTotals(date = LocalDate.of(2026, 12, 25), expensesMinor = 999, incomeMinor = 999),
            ),
        )

        val headers = result.filterIsInstance<HomeListItem.DayHeader>()
        assertEquals(1, headers.size)
        assertEquals(dec29, headers.single().date)
    }
}
