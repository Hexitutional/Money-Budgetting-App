package com.example.budget.ui.balance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.repository.GoalRepository
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.model.Transaction
import com.example.budget.domain.model.TransactionType
import com.example.budget.ui.navigation.BudgetRoutes
import java.time.LocalDate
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
class GoalDetailViewModelTest {
    private lateinit var database: BudgetDatabase
    private lateinit var goalRepository: GoalRepository
    private lateinit var transactionRepository: TransactionRepository
    private val viewModels = mutableListOf<GoalDetailViewModel>()
    private var foodId: Long = 0
    private var partTimeId: Long = 0

    @Before
    fun setUp() {
        database = createTestDatabase()
        goalRepository = GoalRepository(
            gainGoalDao = database.gainGoalDao(),
            goalContributionDao = database.goalContributionDao(),
            transactionDao = database.transactionDao(),
            database = database,
        )
        transactionRepository = TransactionRepository(database.transactionDao())
        runBlocking {
            foodId = database.categoryDao().getActiveByType(TransactionType.EXPENSE)
                .first { it.name == "Food" }.id
            partTimeId = database.categoryDao().getActiveByType(TransactionType.INCOME)
                .first { it.name == "Part-time" }.id
        }
    }

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        database.close()
    }

    private fun createViewModel(goalId: Long): GoalDetailViewModel =
        GoalDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(BudgetRoutes.GOAL_ARG_ID to goalId)),
            goalRepository = goalRepository,
            transactionRepository = transactionRepository,
        ).also { viewModels += it }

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

    private suspend fun GoalDetailViewModel.await(
        predicate: (GoalDetailUiState) -> Boolean,
    ): GoalDetailUiState = withTimeout(5_000) { uiState.first(predicate) }

    @Test
    fun loadsGoalIncomeEntriesAndSavedTotal() = runBlocking {
        val goalId = goalRepository.addGoal("Laptop", 500_00L)
        insertTransaction(TransactionType.INCOME, 120_00L, LocalDate.of(2026, 12, 29), "side gig")
        insertTransaction(TransactionType.INCOME, 200_00L, LocalDate.of(2026, 12, 10))
        insertTransaction(TransactionType.EXPENSE, 50_00L, LocalDate.of(2026, 12, 11), "coffee")

        val viewModel = createViewModel(goalId)
        val state = viewModel.await { !it.isLoading && it.incomeEntries.size == 2 }

        assertEquals("Laptop", state.goal?.name)
        assertEquals(320_00L, state.savedMinor)
        assertEquals(0.64f, state.percent, 0.001f)
        assertFalse(state.isReached)
        assertEquals(listOf("side gig", ""), state.incomeEntries.map { it.transaction.note })
        assertTrue(state.incomeEntries.all { it.transaction.type == TransactionType.INCOME })
    }

    @Test
    fun reached_isTrueWhenAllTimeIncomeAtLeastTarget() = runBlocking {
        val goalId = goalRepository.addGoal("Phone", 100_00L)
        insertTransaction(TransactionType.INCOME, 120_00L, LocalDate.of(2026, 12, 1))

        val state = createViewModel(goalId).await { !it.isLoading && it.incomeEntries.isNotEmpty() }

        assertTrue(state.isReached)
        assertEquals(1f, state.percent, 0.001f)
        assertEquals(120_00L, state.savedMinor)
    }

    @Test
    fun newIncomeEntry_updatesSavedAndList() = runBlocking {
        val goalId = goalRepository.addGoal("Laptop", 500_00L)
        val viewModel = createViewModel(goalId)
        val initial = viewModel.await { !it.isLoading && it.goal != null }
        assertEquals(0L, initial.savedMinor)
        assertTrue(initial.incomeEntries.isEmpty())

        insertTransaction(TransactionType.INCOME, 70_00L, LocalDate.of(2026, 12, 29), "payout")

        val state = viewModel.await { it.incomeEntries.size == 1 && it.savedMinor == 70_00L }
        assertEquals("payout", state.incomeEntries.single().transaction.note)
        assertEquals(70_00L, state.incomeEntries.single().transaction.amountMinor)
    }

    @Test
    fun goalWithoutIncome_hasEmptyEntriesAndZeroPercent() = runBlocking {
        val goalId = goalRepository.addGoal("Laptop", 500_00L)

        val state = createViewModel(goalId).await { !it.isLoading && it.goal != null }

        assertEquals(0L, state.savedMinor)
        assertEquals(0f, state.percent, 0.001f)
        assertFalse(state.isReached)
        assertTrue(state.incomeEntries.isEmpty())
        assertTrue(goalRepository.observeSavedTotals().first().isEmpty())
    }
}
