package com.example.budget.ui.balance

import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.repository.GoalRepository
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
class NewGoalViewModelTest {
    private lateinit var database: BudgetDatabase
    private lateinit var goalRepository: GoalRepository
    private lateinit var viewModel: NewGoalViewModel

    @Before
    fun setUp() {
        database = createTestDatabase()
        goalRepository = GoalRepository(
            gainGoalDao = database.gainGoalDao(),
            goalContributionDao = database.goalContributionDao(),
            transactionDao = database.transactionDao(),
            database = database,
        )
        viewModel = NewGoalViewModel(goalRepository)
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        database.close()
    }

    @Test
    fun initialState_cannotSave() {
        val state = viewModel.uiState.value

        assertEquals("", state.name)
        assertEquals(0L, state.targetMinor)
        assertFalse(state.canSave)
    }

    @Test
    fun nameAndKeypadAmount_buildValidGoalAndSave() = runBlocking {
        viewModel.onNameChanged("  Laptop  ")
        viewModel.onDigit('5')
        viewModel.onDigit('0')
        viewModel.onDigit('0')

        val state = viewModel.uiState.value
        assertEquals("  Laptop  ", state.name)
        assertEquals(500_00L, state.targetMinor)
        assertTrue(state.canSave)

        viewModel.onConfirm()
        withTimeout(5_000) { viewModel.uiState.first { it.isDone } }

        val created = goalRepository.observeActiveGoals().first().single()
        assertEquals("Laptop", created.name)
        assertEquals(500_00L, created.targetMinor)
    }

    @Test
    fun blankNameOrZeroTarget_isRejected() = runBlocking {
        viewModel.onNameChanged("   ")
        viewModel.onDigit('5')
        assertFalse(viewModel.uiState.value.canSave)
        viewModel.onConfirm()
        assertFalse(viewModel.uiState.value.isDone)

        viewModel.onNameChanged("Laptop")
        viewModel.onClear()
        assertFalse(viewModel.uiState.value.canSave)
        viewModel.onConfirm()

        assertTrue(goalRepository.observeActiveGoals().first().isEmpty())
    }

    @Test
    fun operatorsBackspaceAndClear_updateExpression() {
        viewModel.onDigit('1')
        viewModel.onDigit('2')
        viewModel.onOperator('+')
        viewModel.onDigit('3')
        assertEquals(15_00L, viewModel.uiState.value.targetMinor)

        viewModel.onBackspace()
        assertEquals("12+", viewModel.uiState.value.expression)
        // A trailing operator is ignored by the evaluator, so "12+" evaluates to 12.00.
        assertEquals(12_00L, viewModel.uiState.value.targetMinor)

        viewModel.onClear()
        assertEquals("", viewModel.uiState.value.expression)

        viewModel.onDecimal()
        viewModel.onDigit('5')
        assertEquals(".5", viewModel.uiState.value.expression)
        assertEquals(50L, viewModel.uiState.value.targetMinor)
    }

    @Test
    fun decimalAndSecondDecimalAreHandledByCalculatorInput() {
        viewModel.onDigit('1')
        viewModel.onDecimal()
        viewModel.onDigit('5')
        viewModel.onDecimal()
        viewModel.onDigit('0')

        assertEquals("1.50", viewModel.uiState.value.expression)
        assertEquals(1_50L, viewModel.uiState.value.targetMinor)
    }
}
