package com.example.budget.ui.balance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.data.repository.GoalRepository
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.model.GainGoal
import com.example.budget.domain.model.TransactionType
import com.example.budget.domain.model.TransactionWithCategory
import com.example.budget.ui.navigation.BudgetRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** UI state for a goal's detail screen with the income entries that count toward it. */
data class GoalDetailUiState(
    val goal: GainGoal? = null,
    val savedMinor: Long = 0L,
    val incomeEntries: List<TransactionWithCategory> = emptyList(),
    val isLoading: Boolean = true,
) {
    /** Saved / target fraction clamped to 0..1. */
    val percent: Float
        get() {
            val target = goal?.targetMinor ?: return 0f
            if (target <= 0L) return 0f
            return (savedMinor.toDouble() / target).coerceIn(0.0, 1.0).toFloat()
        }

    /** Whether the goal's saved total (all-time income) has reached its target. */
    val isReached: Boolean
        get() = goal?.let { savedMinor >= it.targetMinor } ?: false
}

/** ViewModel for the goal detail route: progress and the income entries feeding the goal. */
@HiltViewModel
class GoalDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val goalRepository: GoalRepository,
    private val transactionRepository: TransactionRepository,
) : ViewModel() {
    private val goalId: Long = savedStateHandle.get<Long>(BudgetRoutes.GOAL_ARG_ID) ?: -1L

    val uiState: StateFlow<GoalDetailUiState> = combine(
        goalRepository.observeGoal(goalId),
        transactionRepository.observeAllTimeSummary(),
        transactionRepository.observeTransactionsByType(TransactionType.INCOME),
    ) { goal, summary, incomeEntries ->
        GoalDetailUiState(
            goal = goal,
            savedMinor = summary.incomeMinor,
            incomeEntries = incomeEntries,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GoalDetailUiState(),
    )
}
