package com.example.budget.ui.balance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.data.repository.GoalRepository
import com.example.budget.domain.model.GainGoal
import com.example.budget.domain.model.GoalContribution
import com.example.budget.ui.navigation.BudgetRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** UI state for a goal's detail screen with its contributions. */
data class GoalDetailUiState(
    val goal: GainGoal? = null,
    val savedMinor: Long = 0L,
    val contributions: List<GoalContribution> = emptyList(),
    val pendingUndo: GoalContribution? = null,
    val isLoading: Boolean = true,
) {
    /** Saved / target fraction clamped to 0..1. */
    val percent: Float
        get() {
            val target = goal?.targetMinor ?: return 0f
            if (target <= 0L) return 0f
            return (savedMinor.toDouble() / target).coerceIn(0.0, 1.0).toFloat()
        }

    /** Whether the goal's saved total has reached its target. */
    val isReached: Boolean
        get() = goal?.let { savedMinor >= it.targetMinor } ?: false
}

/** ViewModel for the goal detail route: progress, contribution list, edit and delete/undo. */
@HiltViewModel
class GoalDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val goalRepository: GoalRepository,
) : ViewModel() {
    private val goalId: Long = savedStateHandle.get<Long>(BudgetRoutes.GOAL_ARG_ID) ?: -1L
    private val pendingUndo = MutableStateFlow<GoalContribution?>(null)

    val uiState: StateFlow<GoalDetailUiState> = combine(
        goalRepository.observeGoal(goalId),
        goalRepository.observeContributions(goalId),
        goalRepository.observeSavedTotals(),
        pendingUndo,
    ) { goal, contributions, savedTotals, deleted ->
        GoalDetailUiState(
            goal = goal,
            savedMinor = savedTotals[goalId] ?: 0L,
            contributions = contributions,
            pendingUndo = deleted,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GoalDetailUiState(),
    )

    /** Updates an existing contribution when its amount is positive. */
    fun updateContribution(contribution: GoalContribution) {
        if (contribution.amountMinor <= 0L) return
        viewModelScope.launch { goalRepository.updateContribution(contribution) }
    }

    /** Deletes [contribution] and keeps it until the Undo snackbar is dismissed. */
    fun deleteContribution(contribution: GoalContribution) {
        viewModelScope.launch {
            goalRepository.deleteContribution(contribution.id)
            pendingUndo.value = contribution
        }
    }

    /** Restores the last deleted contribution. */
    fun undoDelete() {
        val contribution = pendingUndo.value ?: return
        viewModelScope.launch {
            goalRepository.restoreContribution(contribution)
            pendingUndo.value = null
        }
    }

    /** Clears the pending Undo when the snackbar is dismissed without action. */
    fun dismissUndo() {
        pendingUndo.value = null
    }
}
