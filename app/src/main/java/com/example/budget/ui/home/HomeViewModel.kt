package com.example.budget.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.dates.monthRange
import com.example.budget.domain.model.HomeListItem
import com.example.budget.domain.model.MonthSummary
import com.example.budget.domain.model.Transaction
import com.example.budget.domain.usecase.buildHomeList
import com.example.budget.ui.navigation.BudgetRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** UI state for the Home tab. */
data class HomeUiState(
    val month: YearMonth = YearMonth.now(),
    val summary: MonthSummary = MonthSummary(incomeMinor = 0, expensesMinor = 0),
    val items: List<HomeListItem> = emptyList(),
    val isLoading: Boolean = true,
    val expandedEntryId: Long? = null,
    val pendingUndo: Transaction? = null,
)

/** ViewModel for the Home tab: month, SQL summary, date-grouped list and entry actions. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val expandedEntryId = MutableStateFlow<Long?>(null)
    private val pendingUndo = MutableStateFlow<Transaction?>(null)

    init {
        viewModelScope.launch {
            savedStateHandle.getStateFlow<String?>(BudgetRoutes.HOME_MONTH_ARG, null)
                .collect { rawMonth ->
                    if (rawMonth != null) {
                        val month = runCatching { YearMonth.parse(rawMonth) }.getOrNull()
                        if (month != null && !month.isAfter(YearMonth.now())) {
                            expandedEntryId.value = null
                            selectedMonth.value = month
                        }
                        savedStateHandle[BudgetRoutes.HOME_MONTH_ARG] = null
                    }
                }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> = selectedMonth
        .flatMapLatest { month ->
            val range = monthRange(month)
            combine(
                transactionRepository.observeMonthSummary(range.start, range.endExclusive),
                transactionRepository.observeTransactionsInRange(range.start, range.endExclusive),
                transactionRepository.observeDailyTotals(range.start, range.endExclusive),
                expandedEntryId,
                pendingUndo,
            ) { summary, entries, dailyTotals, expandedId, deleted ->
                HomeUiState(
                    month = month,
                    summary = summary,
                    items = buildHomeList(entries, dailyTotals),
                    isLoading = false,
                    expandedEntryId = expandedId,
                    pendingUndo = deleted,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(),
        )

    /** Switches the visible month; future months are ignored. */
    fun onMonthSelected(month: YearMonth) {
        if (month.isAfter(YearMonth.now())) return
        expandedEntryId.value = null
        selectedMonth.value = month
    }

    /** Expands the tapped entry, or collapses it when it is already expanded. */
    fun onEntryToggle(transactionId: Long) {
        expandedEntryId.value = if (expandedEntryId.value == transactionId) null else transactionId
    }

    /** Deletes [transaction] and keeps it until the Undo snackbar is dismissed. */
    fun onDeleteEntry(transaction: Transaction) {
        viewModelScope.launch {
            transactionRepository.deleteTransaction(transaction.id)
            expandedEntryId.value = null
            pendingUndo.value = transaction
        }
    }

    /** Restores the last deleted entry. */
    fun onUndoDelete() {
        val transaction = pendingUndo.value ?: return
        viewModelScope.launch {
            transactionRepository.insertTransaction(transaction)
            pendingUndo.value = null
        }
    }

    /** Clears the pending Undo when the snackbar is dismissed without action. */
    fun onUndoDismissed() {
        pendingUndo.value = null
    }
}
