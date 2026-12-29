package com.example.budget.ui.balance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.data.repository.GoalRepository
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.model.GainGoal
import com.example.budget.domain.model.MonthBalance
import com.example.budget.domain.usecase.computeRunningBalances
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A goal with its progress for display in the Balance tab. */
data class GoalProgress(
    val goal: GainGoal,
    val savedMinor: Long,
    val percent: Float,
    val isReached: Boolean,
)

/** UI state for the Balance tab. */
data class BalanceUiState(
    val totalBalanceMinor: Long = 0L,
    val monthHistory: List<MonthBalance> = emptyList(),
    val goals: List<GoalProgress> = emptyList(),
    val isLoading: Boolean = true,
)

/**
 * ViewModel for the Balance tab: all-time balance, month history and gain goals.
 *
 * Every active goal's saved amount is the all-time total of income transactions; there is no
 * separate manual contribution tracking.
 */
@HiltViewModel
class BalanceViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val goalRepository: GoalRepository,
) : ViewModel() {
    val uiState: StateFlow<BalanceUiState> = combine(
        transactionRepository.observeAllTimeSummary(),
        transactionRepository.observeMonthlyTotals(),
        goalRepository.observeActiveGoals(),
    ) { summary, monthlyTotals, goals ->
        BalanceUiState(
            totalBalanceMinor = summary.netMinor,
            monthHistory = computeRunningBalances(monthlyTotals),
            goals = goals.map { goal ->
                val saved = summary.incomeMinor
                GoalProgress(
                    goal = goal,
                    savedMinor = saved,
                    percent = goalPercent(saved, goal.targetMinor),
                    isReached = saved >= goal.targetMinor,
                )
            },
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BalanceUiState(),
    )

    /** Creates a new goal when the name is non-blank and the target is positive. */
    fun addGoal(name: String, targetMinor: Long) {
        if (name.isBlank() || targetMinor <= 0L) return
        viewModelScope.launch { goalRepository.addGoal(name, targetMinor) }
    }
}

private fun goalPercent(savedMinor: Long, targetMinor: Long): Float =
    if (targetMinor > 0L) {
        (savedMinor.toDouble() / targetMinor).coerceIn(0.0, 1.0).toFloat()
    } else {
        0f
    }
