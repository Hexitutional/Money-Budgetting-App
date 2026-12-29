package com.example.budget.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.dates.monthRange
import com.example.budget.domain.model.HomeListItem
import com.example.budget.domain.model.MonthSummary
import com.example.budget.domain.usecase.buildHomeList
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

/** UI state for the Home tab. */
data class HomeUiState(
    val month: YearMonth = YearMonth.now(),
    val summary: MonthSummary = MonthSummary(incomeMinor = 0, expensesMinor = 0),
    val items: List<HomeListItem> = emptyList(),
    val isLoading: Boolean = true,
)

/** ViewModel for the Home tab: selected month, SQL summary and the date-grouped list. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
) : ViewModel() {
    private val selectedMonth = MutableStateFlow(YearMonth.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> = selectedMonth
        .flatMapLatest { month ->
            val range = monthRange(month)
            combine(
                transactionRepository.observeMonthSummary(range.start, range.endExclusive),
                transactionRepository.observeTransactionsInRange(range.start, range.endExclusive),
                transactionRepository.observeDailyTotals(range.start, range.endExclusive),
            ) { summary, entries, dailyTotals ->
                HomeUiState(
                    month = month,
                    summary = summary,
                    items = buildHomeList(entries, dailyTotals),
                    isLoading = false,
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
        selectedMonth.value = month
    }
}
