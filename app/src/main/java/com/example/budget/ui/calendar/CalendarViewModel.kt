package com.example.budget.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.dates.monthRange
import com.example.budget.domain.model.DailyTotals
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** UI state for the month calendar view. */
data class CalendarUiState(
    val month: YearMonth = YearMonth.now(),
    val dailyTotals: Map<LocalDate, DailyTotals> = emptyMap(),
    val isLoading: Boolean = true,
)

/** ViewModel for the calendar view showing per-day income and expenses. */
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
) : ViewModel() {
    private val selectedMonth = MutableStateFlow(YearMonth.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<CalendarUiState> = selectedMonth
        .flatMapLatest { month ->
            val range = monthRange(month)
            transactionRepository.observeDailyTotals(range.start, range.endExclusive).map { totals ->
                CalendarUiState(
                    month = month,
                    dailyTotals = totals.associateBy { it.date },
                    isLoading = false,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarUiState(),
        )

    /** Shows the previous month. */
    fun onPreviousMonth() {
        selectedMonth.update { it.minusMonths(1) }
    }

    /** Shows the next month; future months are not allowed. */
    fun onNextMonth() {
        selectedMonth.update { current ->
            if (current.isBefore(YearMonth.now())) current.plusMonths(1) else current
        }
    }

    /** Switches to [month]; future months are ignored. */
    fun onMonthSelected(month: YearMonth) {
        if (month.isAfter(YearMonth.now())) return
        selectedMonth.value = month
    }
}
