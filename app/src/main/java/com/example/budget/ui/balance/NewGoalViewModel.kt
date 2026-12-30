package com.example.budget.ui.balance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.data.repository.GoalRepository
import com.example.budget.domain.usecase.CalculatorEvaluator
import com.example.budget.domain.usecase.CalculatorInput
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Maximum length of a goal name in characters. */
const val GOAL_NAME_MAX_LENGTH = 40

/** UI state for the calculator-style New goal screen. */
data class NewGoalUiState(
    val name: String = "",
    val expression: String = "",
    val isSaving: Boolean = false,
    val isDone: Boolean = false,
) {
    /** Evaluated target amount in minor units, or 0 when invalid. */
    val targetMinor: Long
        get() = CalculatorEvaluator.evaluateMinor(expression) ?: 0L

    /** Whether ✓ is enabled: a non-blank name and a positive target. */
    val canSave: Boolean
        get() = name.isNotBlank() && targetMinor > 0L && !isSaving
}

/** ViewModel for the New goal screen: name, target expression on the keypad and save. */
@HiltViewModel
class NewGoalViewModel @Inject constructor(
    private val goalRepository: GoalRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(NewGoalUiState())
    val uiState: StateFlow<NewGoalUiState> = _uiState.asStateFlow()

    /** Updates the goal name, capped at [GOAL_NAME_MAX_LENGTH] characters. */
    fun onNameChanged(name: String) {
        _uiState.update { it.copy(name = name.take(GOAL_NAME_MAX_LENGTH)) }
    }

    /** Appends a digit to the target expression. */
    fun onDigit(digit: Char) {
        _uiState.update { it.copy(expression = CalculatorInput.appendDigit(it.expression, digit)) }
    }

    /** Appends a decimal point to the target expression. */
    fun onDecimal() {
        _uiState.update { it.copy(expression = CalculatorInput.appendDecimal(it.expression)) }
    }

    /** Appends an operator to the target expression. */
    fun onOperator(operator: Char) {
        _uiState.update {
            it.copy(expression = CalculatorInput.appendOperator(it.expression, operator))
        }
    }

    /** Deletes the last character of the target expression. */
    fun onBackspace() {
        _uiState.update { it.copy(expression = CalculatorInput.backspace(it.expression)) }
    }

    /** Clears the target expression. */
    fun onClear() {
        _uiState.update { it.copy(expression = CalculatorInput.clear()) }
    }

    /** Saves the goal when the name is non-blank and the target is positive. */
    fun onConfirm() {
        val state = _uiState.value
        if (!state.canSave) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            goalRepository.addGoal(state.name, state.targetMinor)
            _uiState.update { it.copy(isSaving = false, isDone = true) }
        }
    }
}
