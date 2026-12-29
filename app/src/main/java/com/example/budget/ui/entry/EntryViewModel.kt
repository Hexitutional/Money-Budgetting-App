package com.example.budget.ui.entry

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.R
import com.example.budget.data.repository.CategoryRepository
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.model.Category
import com.example.budget.domain.model.Transaction
import com.example.budget.domain.model.TransactionType
import com.example.budget.domain.money.formatAmountPlain
import com.example.budget.domain.usecase.CalculatorEvaluator
import com.example.budget.domain.usecase.CalculatorInput
import com.example.budget.ui.navigation.BudgetRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UI state for the Entry screen. */
data class EntryUiState(
    val isEditing: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val expression: String = "",
    val evaluatedMinor: Long? = null,
    val date: LocalDate = LocalDate.now(),
    val note: String = "",
    @StringRes val errorMessageRes: Int? = null,
    val isSaving: Boolean = false,
    val isDeleted: Boolean = false,
    val isDone: Boolean = false,
) {
    /** Whether ✓ is enabled: a category is selected and a positive amount is available. */
    val canConfirm: Boolean
        get() {
            if (selectedCategoryId == null || isSaving || isDeleted) return false
            val evaluated = evaluatedMinor
            if (evaluated != null) return evaluated > 0
            if (CalculatorEvaluator.containsOperator(expression)) return true
            val minor = CalculatorEvaluator.evaluateMinor(expression) ?: return false
            return minor > 0
        }
}

/** ViewModel for adding a new entry or editing/deleting an existing one. */
@HiltViewModel
class EntryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
) : ViewModel() {
    private val transactionId: Long =
        savedStateHandle.get<Long>(BudgetRoutes.ENTRY_ARG_TRANSACTION_ID) ?: -1L
    private var originalTransaction: Transaction? = null

    private val _uiState = MutableStateFlow(EntryUiState(isEditing = transactionId > 0))
    val uiState: StateFlow<EntryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.map { it.type }
                .distinctUntilChanged()
                .collectLatest { type ->
                    categoryRepository.observeActiveCategories(type).collect { categories ->
                        _uiState.update { state ->
                            state.copy(
                                categories = categories,
                                selectedCategoryId = state.selectedCategoryId
                                    ?.takeIf { id -> categories.any { it.id == id } },
                            )
                        }
                    }
                }
        }
        if (transactionId > 0) {
            viewModelScope.launch { loadTransaction(transactionId) }
        }
    }

    private suspend fun loadTransaction(id: Long) {
        val transaction = transactionRepository.getTransaction(id) ?: return
        originalTransaction = transaction
        _uiState.update { state ->
            state.copy(
                isEditing = true,
                type = transaction.type,
                selectedCategoryId = transaction.categoryId,
                expression = formatAmountPlain(transaction.amountMinor),
                date = transaction.date,
                note = transaction.note,
            )
        }
    }

    /** Switches the entry type, clears the selected category and error. */
    fun onTypeSelected(type: TransactionType) {
        _uiState.update { state ->
            if (state.type == type) {
                state
            } else {
                state.copy(
                    type = type,
                    categories = emptyList(),
                    selectedCategoryId = null,
                    errorMessageRes = null,
                )
            }
        }
    }

    /** Selects a category from the current grid. */
    fun onCategorySelected(categoryId: Long) {
        _uiState.update { it.copy(selectedCategoryId = categoryId, errorMessageRes = null) }
    }

    /** Appends a digit to the expression. */
    fun onDigit(digit: Char) = editExpression { CalculatorInput.appendDigit(it, digit) }

    /** Appends a decimal point to the expression. */
    fun onDecimal() = editExpression(CalculatorInput::appendDecimal)

    /** Appends or replaces an operator in the expression. */
    fun onOperator(operator: Char) = editExpression { CalculatorInput.appendOperator(it, operator) }

    /** Deletes the last character of the expression. */
    fun onBackspace() = editExpression(CalculatorInput::backspace)

    /** Clears the expression. */
    fun onClear() = editExpression { CalculatorInput.clear() }

    private fun editExpression(transform: (String) -> String) {
        _uiState.update { state ->
            val base = if (state.evaluatedMinor != null) "" else state.expression
            state.copy(
                expression = transform(base),
                evaluatedMinor = null,
                errorMessageRes = null,
            )
        }
    }

    /** Updates the entry date; future dates are ignored. */
    fun onDateSelected(date: LocalDate) {
        if (date.isAfter(LocalDate.now())) return
        _uiState.update { it.copy(date = date) }
    }

    /** Updates the note text. */
    fun onNoteChanged(note: String) {
        _uiState.update { it.copy(note = note) }
    }

    /**
     * Handles ✓: evaluates an expression on the first press, then saves on the next.
     * A result of zero or less shows an error and is not saved.
     */
    fun onConfirmPressed() {
        val state = _uiState.value
        val categoryId = state.selectedCategoryId ?: return
        val evaluated = state.evaluatedMinor
        if (evaluated != null) {
            if (evaluated <= 0) {
                _uiState.update { it.copy(errorMessageRes = R.string.entry_error_amount_positive) }
                return
            }
            save(categoryId, evaluated)
            return
        }
        val minor = CalculatorEvaluator.evaluateMinor(state.expression)
        if (minor == null) {
            _uiState.update { it.copy(errorMessageRes = R.string.entry_error_invalid_expression) }
            return
        }
        if (CalculatorEvaluator.containsOperator(state.expression)) {
            _uiState.update {
                it.copy(
                    evaluatedMinor = minor,
                    errorMessageRes = if (minor <= 0) R.string.entry_error_amount_positive else null,
                )
            }
            return
        }
        if (minor <= 0) {
            _uiState.update { it.copy(errorMessageRes = R.string.entry_error_amount_positive) }
            return
        }
        save(categoryId, minor)
    }

    private fun save(categoryId: Long, amountMinor: Long) {
        if (_uiState.value.isSaving) return
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val existing = originalTransaction
            val transaction = Transaction(
                id = existing?.id ?: 0,
                type = state.type,
                amountMinor = amountMinor,
                categoryId = categoryId,
                note = state.note.trim(),
                date = state.date,
                createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis(),
            )
            if (existing != null) {
                transactionRepository.updateTransaction(transaction)
            } else {
                transactionRepository.insertTransaction(transaction)
            }
            _uiState.update { it.copy(isSaving = false, isDone = true) }
        }
    }

    /** Deletes the transaction being edited. */
    fun onDeleteConfirmed() {
        val existing = originalTransaction ?: return
        viewModelScope.launch {
            transactionRepository.deleteTransaction(existing.id)
            _uiState.update { it.copy(isDeleted = true) }
        }
    }

    /** Restores the transaction after a confirmed delete. */
    fun onUndoDelete() {
        val existing = originalTransaction ?: return
        viewModelScope.launch {
            transactionRepository.insertTransaction(existing)
            _uiState.update { it.copy(isDeleted = false) }
        }
    }
}
