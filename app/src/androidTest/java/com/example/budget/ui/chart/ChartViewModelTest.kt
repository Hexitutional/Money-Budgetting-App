package com.example.budget.ui.chart

import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.model.ChartPeriod
import com.example.budget.domain.model.Transaction
import com.example.budget.domain.model.TransactionType
import java.time.LocalDate
import java.time.Year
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
class ChartViewModelTest {
    private lateinit var database: BudgetDatabase
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var viewModel: ChartViewModel
    private val expenseIds = mutableMapOf<String, Long>()
    private var partTimeId: Long = 0

    private val currentMonth: YearMonth = YearMonth.now()
    private val today: LocalDate = LocalDate.now()

    @Before
    fun setUp() {
        database = createTestDatabase()
        transactionRepository = TransactionRepository(database.transactionDao())
        runBlocking {
            database.categoryDao().getActiveByType(TransactionType.EXPENSE)
                .forEach { expenseIds[it.name] = it.id }
            partTimeId = database.categoryDao().getActiveByType(TransactionType.INCOME)
                .first { it.name == "Part-time" }.id
        }
        viewModel = ChartViewModel(transactionRepository)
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
        categoryName: String,
    ): Long = transactionRepository.insertTransaction(
        Transaction(
            id = 0,
            type = type,
            amountMinor = amountMinor,
            categoryId = if (type == TransactionType.EXPENSE) {
                expenseIds.getValue(categoryName)
            } else {
                partTimeId
            },
            note = "",
            date = date,
            createdAtMillis = 1,
        ),
    )

    private suspend fun awaitState(predicate: (ChartUiState) -> Boolean): ChartUiState =
        withTimeout(5_000) { viewModel.uiState.first(predicate) }

    @Test
    fun emptyData_showsZeroTotalAndNoSlices() = runBlocking {
        val state = awaitState { !it.isLoading }

        assertEquals(0L, state.totalMinor)
        assertTrue(state.slices.isEmpty())
        assertTrue(state.ranked.isEmpty())
    }

    @Test
    fun defaultView_showsCurrentMonthExpensesSortedLargestFirst() = runBlocking {
        val date = currentMonth.atDay(1)
        insert(TransactionType.EXPENSE, 1500, date, "Food")
        insert(TransactionType.EXPENSE, 500, date, "Gas")
        insert(TransactionType.INCOME, 8000, date, "Part-time")

        val state = awaitState { !it.isLoading && it.totalMinor > 0L }

        assertEquals(TransactionType.EXPENSE, state.type)
        assertEquals(ChartPeriod.MONTH, state.period)
        assertEquals(2000L, state.totalMinor)
        assertEquals(listOf("Food", "Gas"), state.ranked.map { it.categoryName })
        assertEquals(75.0, state.slices.first().percent, 0.0001)
        assertEquals(25.0, state.slices.last().percent, 0.0001)
    }

    @Test
    fun switchingType_showsIncomeTotals() = runBlocking {
        val date = currentMonth.atDay(1)
        insert(TransactionType.EXPENSE, 1500, date, "Food")
        insert(TransactionType.INCOME, 8000, date, "Part-time")
        awaitState { !it.isLoading && it.totalMinor == 1500L }

        viewModel.onTypeSelected(TransactionType.INCOME)
        val state = awaitState { it.type == TransactionType.INCOME && it.totalMinor == 8000L }

        assertEquals(listOf("Part-time"), state.ranked.map { it.categoryName })
        assertEquals(100.0, state.slices.single().percent, 0.0001)
    }

    @Test
    fun moreThanFourCategories_produceOtherBucketInSlicesOnly() = runBlocking {
        val date = currentMonth.atDay(1)
        insert(TransactionType.EXPENSE, 500, date, "Food")
        insert(TransactionType.EXPENSE, 400, date, "Gas")
        insert(TransactionType.EXPENSE, 300, date, "Transport")
        insert(TransactionType.EXPENSE, 200, date, "Shopping")
        insert(TransactionType.EXPENSE, 100, date, "Phone")

        val state = awaitState { !it.isLoading && it.totalMinor == 1500L }

        assertEquals(5, state.ranked.size)
        assertEquals(5, state.slices.size)
        val other = state.slices.last()
        assertTrue(other.isOther)
        assertEquals(100L, other.amountMinor)
        assertTrue(state.ranked.none { it.isOther })
    }

    @Test
    fun selectingPreviousMonth_updatesDataAndMonthOptionsSpanFromEarliestEntry() = runBlocking {
        val previousMonth = currentMonth.minusMonths(1)
        insert(TransactionType.EXPENSE, 1000, currentMonth.atDay(1), "Food")
        insert(TransactionType.EXPENSE, 300, previousMonth.atDay(10), "Food")
        awaitState { !it.isLoading && it.totalMinor == 1000L }

        viewModel.onMonthSelected(previousMonth)
        val state = awaitState {
            it.selectedMonth == previousMonth && !it.isLoading && it.totalMinor == 300L
        }

        assertEquals(300L, state.totalMinor)
        assertEquals(previousMonth, state.monthOptions.first())
        assertEquals(currentMonth, state.monthOptions.last())

        viewModel.onMonthSelected(currentMonth.plusMonths(1))
        assertEquals(previousMonth, viewModel.uiState.value.selectedMonth)
    }

    @Test
    fun yearPeriod_aggregatesWholeYearAndBuildsYearOptions() = runBlocking {
        val yearStart = Year.now().atDay(1)
        val previousYear = Year.now().minusYears(1)
        insert(TransactionType.EXPENSE, 1000, currentMonth.atDay(1), "Food")
        insert(TransactionType.EXPENSE, 500, yearStart, "Gas")
        insert(TransactionType.EXPENSE, 900, previousYear.atMonth(6).atDay(15), "Food")
        awaitState { !it.isLoading && it.totalMinor > 0L }

        viewModel.onPeriodSelected(ChartPeriod.YEAR)
        val state = awaitState {
            it.period == ChartPeriod.YEAR && !it.isLoading && it.totalMinor > 0L
        }

        assertEquals(1500L, state.totalMinor)
        assertTrue(state.yearOptions.contains(previousYear))
        assertEquals(Year.now(), state.yearOptions.last())

        viewModel.onYearSelected(previousYear)
        val previousState = awaitState {
            it.selectedYear == previousYear && !it.isLoading
        }
        assertEquals(900L, previousState.totalMinor)
    }

    @Test
    fun dayPeriod_showsOnlySelectedDayAndMovesWithinPast() = runBlocking {
        insert(TransactionType.EXPENSE, 700, today, "Food")
        insert(TransactionType.EXPENSE, 200, today.minusDays(1), "Gas")
        awaitState { !it.isLoading }
        val todayBefore = viewModel.uiState.value.selectedDate

        viewModel.onPeriodSelected(ChartPeriod.DAY)
        val todayState = awaitState {
            it.period == ChartPeriod.DAY && !it.isLoading && it.selectedDate == todayBefore
        }
        assertEquals(700L, todayState.totalMinor)

        viewModel.onNextDay()
        assertEquals(todayBefore, viewModel.uiState.value.selectedDate)

        viewModel.onPreviousDay()
        val yesterdayState = awaitState {
            it.period == ChartPeriod.DAY && it.selectedDate == todayBefore.minusDays(1) && !it.isLoading
        }
        assertEquals(200L, yesterdayState.totalMinor)
    }
}
