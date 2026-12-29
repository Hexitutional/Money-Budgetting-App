package com.example.budget.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.dao.TransactionDao
import com.example.budget.data.local.entity.TransactionEntity
import com.example.budget.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TransactionDaoTest {
    private lateinit var database: BudgetDatabase
    private lateinit var transactionDao: TransactionDao
    private var foodId: Long = 0
    private var transportId: Long = 0
    private var salaryId: Long = 0

    @Before
    fun setUp() {
        database = createTestDatabase()
        transactionDao = database.transactionDao()
        runBlocking {
            val all = database.categoryDao().getAll()
            foodId = all.first { it.name == "Food" && it.type == TransactionType.EXPENSE }.id
            transportId = all.first { it.name == "Transport" && it.type == TransactionType.EXPENSE }.id
            salaryId = all.first { it.name == "Salary" && it.type == TransactionType.INCOME }.id
        }
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun transaction(
        type: TransactionType,
        amountMinor: Long,
        categoryId: Long,
        date: LocalDate,
        createdAtMillis: Long = 1L,
        note: String = "",
    ) = TransactionEntity(
        type = type,
        amountMinor = amountMinor,
        categoryId = categoryId,
        note = note,
        dateEpochDay = date.toEpochDay(),
        createdAtMillis = createdAtMillis,
    )

    @Test
    fun totalsBetween_sumsIncomeAndExpensesFromSql() = runBlocking {
        val december = LocalDate.of(2026, 12, 1)
        val january = LocalDate.of(2027, 1, 1)
        transactionDao.insert(transaction(TransactionType.EXPENSE, 1500, foodId, LocalDate.of(2026, 12, 29)))
        transactionDao.insert(transaction(TransactionType.EXPENSE, 500, foodId, LocalDate.of(2026, 12, 30)))
        transactionDao.insert(transaction(TransactionType.INCOME, 18600, salaryId, LocalDate.of(2026, 12, 29)))
        transactionDao.insert(transaction(TransactionType.EXPENSE, 9900, foodId, LocalDate.of(2027, 1, 2)))

        val totals = transactionDao.observeTotalsBetween(december.toEpochDay(), january.toEpochDay()).first()
        assertEquals(18600L, totals.incomeMinor)
        assertEquals(2000L, totals.expensesMinor)
    }

    @Test
    fun totalsBetween_emptyRangeReturnsZero() = runBlocking {
        val start = LocalDate.of(2025, 1, 1)
        val totals = transactionDao.observeTotalsBetween(start.toEpochDay(), start.plusDays(1).toEpochDay()).first()
        assertEquals(0L, totals.incomeMinor)
        assertEquals(0L, totals.expensesMinor)
    }

    @Test
    fun observeWithCategoryBetween_ordersNewestDateThenNewestCreatedAndJoinsCategory() = runBlocking {
        val first = transactionDao.insert(
            transaction(TransactionType.EXPENSE, 100, foodId, LocalDate.of(2026, 12, 29), createdAtMillis = 100),
        )
        val second = transactionDao.insert(
            transaction(TransactionType.EXPENSE, 200, foodId, LocalDate.of(2026, 12, 29), createdAtMillis = 200),
        )
        val third = transactionDao.insert(
            transaction(TransactionType.EXPENSE, 300, foodId, LocalDate.of(2026, 12, 30), createdAtMillis = 50),
        )

        val rows = transactionDao.observeWithCategoryBetween(
            LocalDate.of(2026, 12, 1).toEpochDay(),
            LocalDate.of(2027, 1, 1).toEpochDay(),
        ).first()

        assertEquals(listOf(third, second, first), rows.map { it.transaction.id })
        assertEquals("Food", rows.first().category.name)
    }

    @Test
    fun dailyTotals_groupsByDayNewestFirst() = runBlocking {
        transactionDao.insert(transaction(TransactionType.EXPENSE, 1500, foodId, LocalDate.of(2026, 12, 29)))
        transactionDao.insert(transaction(TransactionType.EXPENSE, 500, foodId, LocalDate.of(2026, 12, 30)))
        transactionDao.insert(transaction(TransactionType.INCOME, 18600, salaryId, LocalDate.of(2026, 12, 29)))

        val daily = transactionDao.observeDailyTotalsBetween(
            LocalDate.of(2026, 12, 1).toEpochDay(),
            LocalDate.of(2027, 1, 1).toEpochDay(),
        ).first()

        assertEquals(2, daily.size)
        assertEquals(LocalDate.of(2026, 12, 30).toEpochDay(), daily[0].dateEpochDay)
        assertEquals(500L, daily[0].expensesMinor)
        assertEquals(0L, daily[0].incomeMinor)
        assertEquals(LocalDate.of(2026, 12, 29).toEpochDay(), daily[1].dateEpochDay)
        assertEquals(1500L, daily[1].expensesMinor)
        assertEquals(18600L, daily[1].incomeMinor)
    }

    @Test
    fun categoryTotals_groupsByCategoryAndOrdersLargestFirst() = runBlocking {
        transactionDao.insert(transaction(TransactionType.EXPENSE, 1000, foodId, LocalDate.of(2026, 12, 29)))
        transactionDao.insert(transaction(TransactionType.EXPENSE, 500, foodId, LocalDate.of(2026, 12, 30)))
        transactionDao.insert(transaction(TransactionType.EXPENSE, 2000, transportId, LocalDate.of(2026, 12, 29)))
        transactionDao.insert(transaction(TransactionType.INCOME, 9999, salaryId, LocalDate.of(2026, 12, 29)))

        val totals = transactionDao.observeCategoryTotals(
            TransactionType.EXPENSE,
            LocalDate.of(2026, 12, 1).toEpochDay(),
            LocalDate.of(2027, 1, 1).toEpochDay(),
        ).first()

        assertEquals(2, totals.size)
        assertEquals(transportId, totals[0].categoryId)
        assertEquals(2000L, totals[0].totalMinor)
        assertEquals("Transport", totals[0].categoryName)
        assertEquals(foodId, totals[1].categoryId)
        assertEquals(1500L, totals[1].totalMinor)
    }

    @Test
    fun monthlyTotals_groupsByMonthNewestFirst() = runBlocking {
        transactionDao.insert(transaction(TransactionType.EXPENSE, 1500, foodId, LocalDate.of(2026, 11, 15)))
        transactionDao.insert(transaction(TransactionType.INCOME, 18600, salaryId, LocalDate.of(2026, 12, 29)))
        transactionDao.insert(transaction(TransactionType.EXPENSE, 500, foodId, LocalDate.of(2026, 12, 30)))

        val monthly = transactionDao.observeMonthlyTotals().first()
        assertEquals(2, monthly.size)
        assertEquals(YearMonth.of(2026, 12).toString(), monthly[0].month)
        assertEquals(18600L, monthly[0].incomeMinor)
        assertEquals(500L, monthly[0].expensesMinor)
        assertEquals(YearMonth.of(2026, 11).toString(), monthly[1].month)
        assertEquals(1500L, monthly[1].expensesMinor)
    }

    @Test
    fun updateAndDelete_modifyStoredRow() = runBlocking {
        val id = transactionDao.insert(transaction(TransactionType.EXPENSE, 1500, foodId, LocalDate.of(2026, 12, 29)))
        val stored = transactionDao.getById(id)!!
        transactionDao.update(stored.copy(amountMinor = 2500, note = "lunch"))

        val updated = transactionDao.getById(id)!!
        assertEquals(2500L, updated.amountMinor)
        assertEquals("lunch", updated.note)

        transactionDao.deleteById(id)
        assertNull(transactionDao.getById(id))
    }
}
