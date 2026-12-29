package com.example.budget.ui.calendar

import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.model.Transaction
import com.example.budget.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalendarViewModelTest {
    private lateinit var database: BudgetDatabase
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var viewModel: CalendarViewModel
    private var foodId: Long = 0
    private var partTimeId: Long = 0

    private val currentMonth: YearMonth = YearMonth.now()

    @Before
    fun setUp() {
        database = createTestDatabase()
        transactionRepository = TransactionRepository(database.transactionDao())
        runBlocking {
            foodId = database.categoryDao().getActiveByType(TransactionType.EXPENSE)
                .first { it.name == "Food" }.id
            partTimeId = database.categoryDao().getActiveByType(TransactionType.INCOME)
                .first { it.name == "Part-time" }.id
        }
        viewModel = CalendarViewModel(transactionRepository)
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        database.close()
    }

    private suspend fun insert(
        type: TransactionType,
        amountMinor: Long,
        date: LocalDate,
    ): Long = transactionRepository.insertTransaction(
        Transaction(
            id = 0,
            type = type,
            amountMinor = amountMinor,
            categoryId = if (type == TransactionType.EXPENSE) foodId else partTimeId,
            note = "",
            date = date,
            createdAtMillis = 1,
        ),
    )

    private suspend fun awaitState(predicate: (CalendarUiState) -> Boolean): CalendarUiState =
        withTimeout(5_000) { viewModel.uiState.first(predicate) }

    @Test
    fun emptyMonth_hasNoDailyTotals() = runBlocking {
        val state = awaitState { !it.isLoading && it.month == currentMonth }

        assertTrue(state.dailyTotals.isEmpty())
    }

    @Test
    fun currentMonth_groupsExpensesAndIncomePerDay() = runBlocking {
        val day1 = currentMonth.atDay(1)
        val day2 = currentMonth.atDay(2)
        insert(TransactionType.EXPENSE, 1500, day1)
        insert(TransactionType.EXPENSE, 420, day1)
        insert(TransactionType.INCOME, 8600, day2)

        val state = awaitState {
            !it.isLoading && it.month == currentMonth && it.dailyTotals.isNotEmpty()
        }

        assertEquals(1500L + 420L, state.dailyTotals[day1]!!.expensesMinor)
        assertEquals(0L, state.dailyTotals[day1]!!.incomeMinor)
        assertEquals(8600L, state.dailyTotals[day2]!!.incomeMinor)
        assertEquals(0L, state.dailyTotals[day2]!!.expensesMinor)
    }

    @Test
    fun previousAndNextMonth_switchTheVisibleMonth() = runBlocking {
        val previousMonth = currentMonth.minusMonths(1)
        insert(TransactionType.EXPENSE, 1000, previousMonth.atDay(10))
        awaitState { !it.isLoading && it.month == currentMonth }

        viewModel.onPreviousMonth()
        val previous = awaitState { !it.isLoading && it.month == previousMonth }
        assertEquals(1000L, previous.dailyTotals[previousMonth.atDay(10)]!!.expensesMinor)

        viewModel.onNextMonth()
        val back = awaitState { !it.isLoading && it.month == currentMonth }
        assertEquals(currentMonth, back.month)
    }

    @Test
    fun nextMonth_isIgnoredAtCurrentMonth() = runBlocking {
        awaitState { !it.isLoading && it.month == currentMonth }

        viewModel.onNextMonth()

        assertEquals(currentMonth, viewModel.uiState.value.month)
    }

    @Test
    fun onMonthSelected_jumpsToChosenPastMonthAndIgnoresFuture() = runBlocking {
        awaitState { !it.isLoading && it.month == currentMonth }
        val target = currentMonth.minusMonths(5)

        viewModel.onMonthSelected(target)
        awaitState { !it.isLoading && it.month == target }

        viewModel.onMonthSelected(currentMonth.plusMonths(1))
        assertEquals(target, viewModel.uiState.value.month)
    }
}
