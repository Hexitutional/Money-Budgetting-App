package com.example.budget.ui.balance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.data.repository.CategoryRepository
import com.example.budget.data.repository.GoalRepository
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.model.Category
import com.example.budget.domain.model.GainGoal
import com.example.budget.domain.model.MonthBalance
import com.example.budget.domain.model.TransactionType
import com.example.budget.domain.usecase.computeRunningBalances
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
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
    val incomeCategories: List<Category> = emptyList(),
    val isLoading: Boolean = true,
)

/** ViewModel for the Balance tab: all-time balance, month history and gain goals. */
@HiltViewModel
class BalanceViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val goalRepository: GoalRepository,
    private val categoryRepository: CategoryRepository,
) : ViewModel() {
    val uiState: StateFlow<BalanceUiState> = combine(
        transactionRepository.observeAllTimeSummary(),
        transactionRepository.observeMonthlyTotals(),
        goalRepository.observeActiveGoals(),
        goalRepository.observeSavedTotals(),
        categoryRepository.observeActiveCategories(TransactionType.INCOME),
    ) { summary, monthlyTotals, goals, savedTotals, incomeCategories ->
        BalanceUiState(
            totalBalanceMinor = summary.netMinor,
            monthHistory = computeRunningBalances(monthlyTotals),
            goals = goals.map { goal ->
                val saved = savedTotals[goal.id] ?: 0L
                GoalProgress(
                    goal = goal,
                    savedMinor = saved,
                    percent = goalPercent(saved, goal.targetMinor),
                    isReached = saved >= goal.targetMinor,
                )
            },
            incomeCategories = incomeCategories,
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

    /**
     * Adds a contribution to [goalId]. When [alsoRecordAsIncome] is true, [incomeCategoryId]
     * must be provided; the repository then creates the matching income entry atomically.
     */
    fun addContribution(
        goalId: Long,
        amountMinor: Long,
        date: LocalDate,
        note: String,
        alsoRecordAsIncome: Boolean,
        incomeCategoryId: Long?,
    ) {
        if (amountMinor <= 0L) return
        if (alsoRecordAsIncome && incomeCategoryId == null) return
        viewModelScope.launch {
            goalRepository.addContribution(
                goalId = goalId,
                amountMinor = amountMinor,
                date = date,
                note = note,
                alsoRecordAsIncome = alsoRecordAsIncome,
                incomeCategoryId = incomeCategoryId,
            )
        }
    }
}

private fun goalPercent(savedMinor: Long, targetMinor: Long): Float =
    if (targetMinor > 0L) {
        (savedMinor.toDouble() / targetMinor).coerceIn(0.0, 1.0).toFloat()
    } else {
        0f
    }
