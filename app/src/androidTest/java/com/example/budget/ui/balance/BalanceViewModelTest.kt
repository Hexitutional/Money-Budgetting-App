package com.example.budget.ui.balance

import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.repository.CategoryRepository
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
    private lateinit var categoryRepository: CategoryRepository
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
        categoryRepository = CategoryRepository(database.categoryDao())
        runBlocking {
            foodId = database.categoryDao().getActiveByType(TransactionType.EXPENSE)
                .first { it.name == "Food" }.id
            partTimeId = database.categoryDao().getActiveByType(TransactionType.INCOME)
                .first { it.name == "Part-time" }.id
        }
        viewModel = BalanceViewModel(transactionRepository, goalRepository, categoryRepository)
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
    ) = transactionRepository.insertTransaction(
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

    private suspend fun awaitState(predicate: (BalanceUiState) -> Boolean): BalanceUiState =
        withTimeout(5_000) { viewModel.uiState.first(predicate) }

    @Test
    fun emptyState_hasZeroBalanceAndEmptySectionsWithIncomeCategories() = runBlocking {
        val state = awaitState { !it.isLoading }

        assertEquals(0L, state.totalBalanceMinor)
        assertTrue(state.monthHistory.isEmpty())
        assertTrue(state.goals.isEmpty())
        assertTrue(state.incomeCategories.any { it.name == "Part-time" })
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
    fun goals_showSavedProgressAndReachedState() = runBlocking {
        val laptopId = goalRepository.addGoal("Laptop", 100_00L)
        goalRepository.addGoal("Phone", 50_00L)
        goalRepository.addContribution(laptopId, 40_00L, today, "first gig")

        val state = awaitState { !it.isLoading && it.goals.size == 2 && it.goals.any { g -> g.savedMinor > 0L } }

        val laptop = state.goals.first { it.goal.id == laptopId }
        assertEquals("Laptop", laptop.goal.name)
        assertEquals(40_00L, laptop.savedMinor)
        assertEquals(0.4f, laptop.percent, 0.001f)
        assertFalse(laptop.isReached)

        val phone = state.goals.first { it.goal.name == "Phone" }
        assertEquals(0f, phone.percent, 0.001f)
        assertFalse(phone.isReached)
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

    @Test
    fun addContribution_withIncomeSwitchOff_doesNotCreateIncomeTransaction() = runBlocking {
        val goalId = goalRepository.addGoal("Laptop", 500_00L)
        awaitState { !it.isLoading }

        viewModel.addContribution(
            goalId = goalId,
            amountMinor = 100_00L,
            date = today,
            note = "payout",
            alsoRecordAsIncome = false,
            incomeCategoryId = null,
        )
        val state = awaitState { !it.isLoading && it.goals.any { g -> g.savedMinor == 100_00L } }

        assertEquals(100_00L, state.goals.single().savedMinor)
        assertEquals(0L, transactionRepository.observeAllTimeSummary().first().incomeMinor)
    }

    @Test
    fun addContribution_withIncomeSwitchOn_createsIncomeInChosenCategory() = runBlocking {
        val goalId = goalRepository.addGoal("Laptop", 500_00L)
        awaitState { !it.isLoading }

        viewModel.addContribution(
            goalId = goalId,
            amountMinor = 150_00L,
            date = today,
            note = "payout",
            alsoRecordAsIncome = true,
            incomeCategoryId = partTimeId,
        )
        val state = awaitState { !it.isLoading && it.goals.any { g -> g.savedMinor == 150_00L } }

        assertEquals(150_00L, state.goals.single().savedMinor)
        assertEquals(150_00L, transactionRepository.observeAllTimeSummary().first().incomeMinor)
        val income = transactionRepository.observeCategoryTotals(
            TransactionType.INCOME,
            currentMonth.atDay(1),
            currentMonth.plusMonths(1).atDay(1),
        ).first()
        assertEquals(partTimeId, income.single().categoryId)
    }

    @Test
    fun addContribution_withIncomeSwitchOnButNoCategory_isIgnored() = runBlocking {
        val goalId = goalRepository.addGoal("Laptop", 500_00L)
        awaitState { !it.isLoading }

        viewModel.addContribution(
            goalId = goalId,
            amountMinor = 150_00L,
            date = today,
            note = "",
            alsoRecordAsIncome = true,
            incomeCategoryId = null,
        )

        assertTrue(goalRepository.observeSavedTotals().first().isEmpty())
        assertEquals(0L, transactionRepository.observeAllTimeSummary().first().incomeMinor)
    }

    @Test
    fun addContribution_canReachGoal() = runBlocking {
        val goalId = goalRepository.addGoal("Phone", 100_00L)
        awaitState { !it.isLoading }

        viewModel.addContribution(goalId, 100_00L, today, "", false, null)
        val state = awaitState { !it.isLoading && it.goals.any { g -> g.isReached } }

        val goal = state.goals.single()
        assertEquals(100_00L, goal.savedMinor)
        assertEquals(1f, goal.percent, 0.001f)
        assertTrue(goal.isReached)
    }
}
