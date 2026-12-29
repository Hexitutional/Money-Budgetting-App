package com.example.budget.ui.balance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.repository.GoalRepository
import com.example.budget.ui.navigation.BudgetRoutes
import java.time.LocalDate
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GoalDetailViewModelTest {
    private lateinit var database: BudgetDatabase
    private lateinit var goalRepository: GoalRepository
    private val viewModels = mutableListOf<GoalDetailViewModel>()

    @Before
    fun setUp() {
        database = createTestDatabase()
        goalRepository = GoalRepository(
            gainGoalDao = database.gainGoalDao(),
            goalContributionDao = database.goalContributionDao(),
            transactionDao = database.transactionDao(),
            database = database,
        )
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
        ).also { viewModels += it }

    private suspend fun GoalDetailViewModel.await(
        predicate: (GoalDetailUiState) -> Boolean,
    ): GoalDetailUiState = withTimeout(5_000) { uiState.first(predicate) }

    @Test
    fun loadsGoalContributionsAndSavedTotal() = runBlocking {
        val goalId = goalRepository.addGoal("Laptop", 500_00L)
        goalRepository.addContribution(goalId, 100_00L, LocalDate.of(2026, 12, 10), "first")
        goalRepository.addContribution(goalId, 250_00L, LocalDate.of(2026, 12, 20), "second")

        val viewModel = createViewModel(goalId)
        val state = viewModel.await { !it.isLoading && it.contributions.size == 2 }

        assertEquals("Laptop", state.goal?.name)
        assertEquals(350_00L, state.savedMinor)
        assertEquals(0.7f, state.percent, 0.001f)
        assertFalse(state.isReached)
        assertEquals(listOf("second", "first"), state.contributions.map { it.note })
    }

    @Test
    fun reached_isTrueWhenSavedAtLeastTarget() = runBlocking {
        val goalId = goalRepository.addGoal("Phone", 100_00L)
        goalRepository.addContribution(goalId, 120_00L, LocalDate.of(2026, 12, 1), "")

        val state = createViewModel(goalId).await { !it.isLoading && it.contributions.isNotEmpty() }

        assertTrue(state.isReached)
        assertEquals(1f, state.percent, 0.001f)
    }

    @Test
    fun updateContribution_changesAmountDateAndNote() = runBlocking {
        val goalId = goalRepository.addGoal("Laptop", 500_00L)
        goalRepository.addContribution(goalId, 100_00L, LocalDate.of(2026, 12, 10), "first")
        val viewModel = createViewModel(goalId)
        val initial = viewModel.await { !it.isLoading && it.contributions.isNotEmpty() }
        val contribution = initial.contributions.single()

        val newDate = LocalDate.of(2026, 12, 15)
        viewModel.updateContribution(
            contribution.copy(amountMinor = 150_00L, date = newDate, note = "updated"),
        )
        val state = viewModel.await {
            !it.isLoading &&
                it.contributions.singleOrNull()?.amountMinor == 150_00L &&
                it.savedMinor == 150_00L
        }

        val updated = state.contributions.single()
        assertEquals(150_00L, updated.amountMinor)
        assertEquals(newDate, updated.date)
        assertEquals("updated", updated.note)
        assertEquals(150_00L, state.savedMinor)
    }

    @Test
    fun updateContributionWithZeroAmount_isIgnored() = runBlocking {
        val goalId = goalRepository.addGoal("Laptop", 500_00L)
        goalRepository.addContribution(goalId, 100_00L, LocalDate.of(2026, 12, 10), "first")
        val viewModel = createViewModel(goalId)
        val initial = viewModel.await { !it.isLoading && it.contributions.isNotEmpty() }

        viewModel.updateContribution(initial.contributions.single().copy(amountMinor = 0L))

        assertEquals(100_00L, goalRepository.observeSavedTotals().first()[goalId])
    }

    @Test
    fun deleteContribution_showsUndo_andUndoRestoresIt() = runBlocking {
        val goalId = goalRepository.addGoal("Laptop", 500_00L)
        goalRepository.addContribution(goalId, 100_00L, LocalDate.of(2026, 12, 10), "first")
        val viewModel = createViewModel(goalId)
        val initial = viewModel.await { !it.isLoading && it.contributions.isNotEmpty() }
        val contribution = initial.contributions.single()

        viewModel.deleteContribution(contribution)
        val afterDelete = viewModel.await {
            it.pendingUndo?.id == contribution.id &&
                it.contributions.isEmpty() &&
                it.savedMinor == 0L
        }
        assertEquals(0L, afterDelete.savedMinor)

        viewModel.undoDelete()
        val afterUndo = viewModel.await {
            it.pendingUndo == null &&
                it.contributions.any { c -> c.id == contribution.id } &&
                it.savedMinor == 100_00L
        }
        assertEquals(100_00L, afterUndo.savedMinor)
    }

    @Test
    fun dismissUndo_clearsPendingUndoWithoutRestoring() = runBlocking {
        val goalId = goalRepository.addGoal("Laptop", 500_00L)
        goalRepository.addContribution(goalId, 100_00L, LocalDate.of(2026, 12, 10), "first")
        val viewModel = createViewModel(goalId)
        val initial = viewModel.await { !it.isLoading && it.contributions.isNotEmpty() }

        viewModel.deleteContribution(initial.contributions.single())
        viewModel.await { it.pendingUndo != null }

        viewModel.dismissUndo()
        val state = viewModel.await {
            it.pendingUndo == null && it.contributions.isEmpty() && it.savedMinor == 0L
        }

        assertNull(state.pendingUndo)
        assertTrue(goalRepository.observeSavedTotals().first().isEmpty())
    }
}
