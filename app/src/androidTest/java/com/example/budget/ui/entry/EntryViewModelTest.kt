package com.example.budget.ui.entry

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.R
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.repository.CategoryRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EntryViewModelTest {
    private lateinit var database: BudgetDatabase
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var transactionRepository: TransactionRepository
    private val viewModels = mutableListOf<EntryViewModel>()
    private var foodId: Long = 0

    @Before
    fun setUp() {
        database = createTestDatabase()
        categoryRepository = CategoryRepository(database.categoryDao())
        transactionRepository = TransactionRepository(database.transactionDao())
        runBlocking {
            foodId = database.categoryDao().getActiveByType(TransactionType.EXPENSE)
                .first { it.name == "Food" }.id
        }
    }

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        database.close()
    }

    private fun createViewModel(transactionId: Long? = null): EntryViewModel {
        val args: Map<String, Any?> = if (transactionId == null) {
            emptyMap()
        } else {
            mapOf(BudgetRoutes.ENTRY_ARG_TRANSACTION_ID to transactionId)
        }
        return EntryViewModel(
            savedStateHandle = SavedStateHandle(args),
            categoryRepository = categoryRepository,
            transactionRepository = transactionRepository,
        ).also { viewModels += it }
    }

    private fun EntryViewModel.type(expression: String) {
        expression.forEach { character ->
            when (character) {
                '+', '-' -> onOperator(character)
                '.' -> onDecimal()
                else -> onDigit(character)
            }
        }
    }

    @Test
    fun savesExpressionAfterEvaluationAndReturnsDone() = runBlocking {
        val viewModel = createViewModel()
        withTimeout(5_000) { viewModel.uiState.first { it.categories.isNotEmpty() } }
        viewModel.onCategorySelected(foodId)
        viewModel.type("12.5+3")

        assertFalse(viewModel.uiState.value.isDone)
        viewModel.onConfirmPressed()
        assertEquals(1550L, viewModel.uiState.value.evaluatedMinor)

        viewModel.onConfirmPressed()
        withTimeout(5_000) { viewModel.uiState.first { it.isDone } }

        val rows = database.transactionDao()
            .observeWithCategoryBetween(Long.MIN_VALUE, Long.MAX_VALUE)
            .first()
        assertEquals(1, rows.size)
        assertEquals(1550L, rows.first().transaction.amountMinor)
        assertEquals(foodId, rows.first().transaction.categoryId)
        assertEquals(TransactionType.EXPENSE, rows.first().transaction.type)
    }

    @Test
    fun negativeExpression_showsErrorAndDoesNotSave() = runBlocking {
        val viewModel = createViewModel()
        withTimeout(5_000) { viewModel.uiState.first { it.categories.isNotEmpty() } }
        viewModel.onCategorySelected(foodId)
        viewModel.type("5-8")

        viewModel.onConfirmPressed()
        assertEquals(-300L, viewModel.uiState.value.evaluatedMinor)
        assertEquals(R.string.entry_error_amount_positive, viewModel.uiState.value.errorMessageRes)
        assertFalse(viewModel.uiState.value.canConfirm)

        viewModel.onConfirmPressed()
        assertFalse(viewModel.uiState.value.isDone)
        assertTrue(
            database.transactionDao()
                .observeWithCategoryBetween(Long.MIN_VALUE, Long.MAX_VALUE)
                .first()
                .isEmpty(),
        )
    }

    @Test
    fun switchingType_clearsSelectedCategoryAndLoadsIncomeCategories() = runBlocking {
        val viewModel = createViewModel()
        withTimeout(5_000) { viewModel.uiState.first { it.categories.isNotEmpty() } }
        viewModel.onCategorySelected(foodId)
        assertEquals(foodId, viewModel.uiState.value.selectedCategoryId)

        viewModel.onTypeSelected(TransactionType.INCOME)
        assertNull(viewModel.uiState.value.selectedCategoryId)
        val state = withTimeout(5_000) {
            viewModel.uiState.first { it.type == TransactionType.INCOME && it.categories.isNotEmpty() }
        }
        assertTrue(state.categories.all { it.type == TransactionType.INCOME })
    }

    @Test
    fun editMode_prefillsAndDeleteThenUndoRestoresTransaction() = runBlocking {
        val transactionId = transactionRepository.insertTransaction(
            Transaction(
                id = 0,
                type = TransactionType.EXPENSE,
                amountMinor = 2500,
                categoryId = foodId,
                note = "lunch",
                date = LocalDate.of(2026, 12, 27),
                createdAtMillis = 1234L,
            ),
        )
        val viewModel = createViewModel(transactionId)
        val state = withTimeout(5_000) { viewModel.uiState.first { it.expression.isNotEmpty() } }

        assertTrue(state.isEditing)
        assertEquals(TransactionType.EXPENSE, state.type)
        assertEquals(foodId, state.selectedCategoryId)
        assertEquals("25", state.expression)
        assertEquals(LocalDate.of(2026, 12, 27), state.date)
        assertEquals("lunch", state.note)

        viewModel.onDeleteConfirmed()
        withTimeout(5_000) { viewModel.uiState.first { it.isDeleted } }
        assertNull(transactionRepository.getTransaction(transactionId))

        viewModel.onUndoDelete()
        withTimeout(5_000) { viewModel.uiState.first { !it.isDeleted } }
        val restored = transactionRepository.getTransaction(transactionId)
        assertEquals(2500L, restored?.amountMinor)
        assertEquals("lunch", restored?.note)
    }
}
