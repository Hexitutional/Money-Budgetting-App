package com.example.budget.ui.balance

import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.repository.GoalRepository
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BalanceViewModelTest {
    private lateinit var database: BudgetDatabase
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var goalRepository: GoalRepository
    private lateinit var viewModel: BalanceViewModel
    private var foodId: Long = 0
    private var partTimeId: Long = 0

    private val currentMonth: YearMonth = YearMonth.now()
    private val today: LocalDate = LocalDate.now()

    @Before
    fun setUp() {
        database = createTestDatabase()
        transactionRepository = TransactionRepository(database.transactionDao())
        goalRepository = GoalRepository(
            gainGoalDao = database.gainGoalDao(),
            goalContributionDao = database.goalContributionDao(),
            transactionDao = database.transactionDao(),
            database = database,
        )
        runBlocking {
            foodId = database.categoryDao().getActiveByType(TransactionType.EXPENSE)
                .first { it.name == "Food" }.id
            partTimeId = database.categoryDao().getActiveByType(TransactionType.INCOME)
                .first { it.name == "Part-time" }.id
        }
        viewModel = BalanceViewModel(transactionRepository, goalRepository)
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        database.close()
    }

    private suspend fun insertTransaction(
        type: TransactionType,
        amountMinor: Long,
        date: LocalDate,
        note: String = "",
    ) = transactionRepository.insertTransaction(
        Transaction(
            id = 0,
            type = type,
            amountMinor = amountMinor,
            categoryId = if (type == TransactionType.EXPENSE) foodId else partTimeId,
            note = note,
            date = date,
            createdAtMillis = 1,
        ),
    )

    private suspend fun awaitState(predicate: (BalanceUiState) -> Boolean): BalanceUiState =
        withTimeout(5_000) { viewModel.uiState.first(predicate) }

    @Test
    fun emptyState_hasZeroBalanceAndEmptySections() = runBlocking {
        val state = awaitState { !it.isLoading }

        assertEquals(0L, state.totalBalanceMinor)
        assertTrue(state.monthHistory.isEmpty())
        assertTrue(state.goals.isEmpty())
    }

    @Test
    fun totalBalanceAndMonthHistory_includeRunningBalances() = runBlocking {
        val previousMonth = currentMonth.minusMonths(1)
        insertTransaction(TransactionType.INCOME, 200_00L, previousMonth.atDay(15))
        insertTransaction(TransactionType.EXPENSE, 50_00L, previousMonth.atDay(16))
        insertTransaction(TransactionType.INCOME, 100_00L, currentMonth.atDay(1))
        insertTransaction(TransactionType.EXPENSE, 300_00L, currentMonth.atDay(2))

        val state = awaitState { !it.isLoading && it.monthHistory.size == 2 }

        assertEquals(-50_00L, state.totalBalanceMinor)
        assertEquals(currentMonth, state.monthHistory[0].yearMonth)
        assertEquals(100_00L, state.monthHistory[0].incomeMinor)
        assertEquals(300_00L, state.monthHistory[0].expensesMinor)
        assertEquals(-200_00L, state.monthHistory[0].netMinor)
        assertEquals(-50_00L, state.monthHistory[0].runningBalanceMinor)
        assertEquals(previousMonth, state.monthHistory[1].yearMonth)
        assertEquals(150_00L, state.monthHistory[1].runningBalanceMinor)
    }

    @Test
    fun everyGoal_countsAllTimeIncomeAsSaved() = runBlocking {
        goalRepository.addGoal("Laptop", 100_00L)
        goalRepository.addGoal("Phone", 30_00L)
        insertTransaction(TransactionType.INCOME, 40_00L, today, "side gig")
        insertTransaction(TransactionType.EXPENSE, 10_00L, today, "coffee")

        val state = awaitState { !it.isLoading && it.goals.size == 2 && it.goals.any { g -> g.savedMinor > 0L } }

        val laptop = state.goals.first { it.goal.name == "Laptop" }
        assertEquals(40_00L, laptop.savedMinor)
        assertEquals(0.4f, laptop.percent, 0.001f)
        assertFalse(laptop.isReached)

        val phone = state.goals.first { it.goal.name == "Phone" }
        assertEquals(40_00L, phone.savedMinor)
        assertEquals(1f, phone.percent, 0.001f)
        assertTrue(phone.isReached)
    }

    @Test
    fun goalsWithNoIncome_haveZeroSaved() = runBlocking {
        goalRepository.addGoal("Laptop", 500_00L)
        insertTransaction(TransactionType.EXPENSE, 25_00L, today)

        val state = awaitState { !it.isLoading && it.goals.isNotEmpty() }

        val laptop = state.goals.single()
        assertEquals(0L, laptop.savedMinor)
        assertEquals(0f, laptop.percent, 0.001f)
        assertFalse(laptop.isReached)
    }

    @Test
    fun goals_reactToNewIncomeEntries() = runBlocking {
        goalRepository.addGoal("Laptop", 100_00L)
        awaitState { !it.isLoading && it.goals.isNotEmpty() }

        insertTransaction(TransactionType.INCOME, 25_00L, today, "first")
        val afterFirst = awaitState { !it.isLoading && it.goals.single().savedMinor == 25_00L }
        assertEquals(0.25f, afterFirst.goals.single().percent, 0.001f)

        insertTransaction(TransactionType.INCOME, 80_00L, today, "second")
        val afterSecond = awaitState { !it.isLoading && it.goals.single().savedMinor == 105_00L }
        assertEquals(1f, afterSecond.goals.single().percent, 0.001f)
        assertTrue(afterSecond.goals.single().isReached)
    }

    @Test
    fun addGoal_createsGoalAndShowsItInState() = runBlocking {
        awaitState { !it.isLoading }

        viewModel.addGoal("  Laptop  ", 500_00L)
        val state = awaitState { !it.isLoading && it.goals.isNotEmpty() }

        assertEquals("Laptop", state.goals.single().goal.name)
        assertEquals(500_00L, state.goals.single().goal.targetMinor)
    }

    @Test
    fun addGoal_ignoresBlankNameOrNonPositiveTarget() = runBlocking {
        awaitState { !it.isLoading }

        viewModel.addGoal("   ", 100_00L)
        viewModel.addGoal("Laptop", 0L)

        assertTrue(goalRepository.observeActiveGoals().first().isEmpty())
    }
}
