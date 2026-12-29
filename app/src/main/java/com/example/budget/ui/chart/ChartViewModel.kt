package com.example.budget.ui.chart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.data.repository.TransactionRepository
import com.example.budget.domain.dates.DateRange
import com.example.budget.domain.dates.dayRange
import com.example.budget.domain.dates.monthRange
import com.example.budget.domain.dates.yearRange
import com.example.budget.domain.model.ChartPeriod
import com.example.budget.domain.model.ChartSlice
import com.example.budget.domain.model.TransactionType
import com.example.budget.domain.usecase.buildChartSlices
import com.example.budget.domain.usecase.buildRankedSlices
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** UI state for the Chart tab. */
data class ChartUiState(
    val type: TransactionType = TransactionType.EXPENSE,
    val period: ChartPeriod = ChartPeriod.MONTH,
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedYear: Year = Year.now(),
    val monthOptions: List<YearMonth> = listOf(YearMonth.now()),
    val yearOptions: List<Year> = listOf(Year.now()),
    val totalMinor: Long = 0L,
    val slices: List<ChartSlice> = emptyList(),
    val ranked: List<ChartSlice> = emptyList(),
    val isLoading: Boolean = true,
)

/** ViewModel for the Chart tab: type switch, Day/Month/Year filter and SQL-backed slices. */
@HiltViewModel
class ChartViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
) : ViewModel() {
    private val selectedType = MutableStateFlow(TransactionType.EXPENSE)
    private val selectedPeriod = MutableStateFlow(ChartPeriod.MONTH)
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val selectedYear = MutableStateFlow(Year.now())

    private data class Selection(
        val type: TransactionType,
        val period: ChartPeriod,
        val date: LocalDate,
        val month: YearMonth,
        val year: Year,
    ) {
        fun resolveRange(): DateRange = when (period) {
            ChartPeriod.DAY -> dayRange(date)
            ChartPeriod.MONTH -> monthRange(month)
            ChartPeriod.YEAR -> yearRange(year)
        }
    }

    private data class RangeData(
        val totalMinor: Long,
        val slices: List<ChartSlice>,
        val ranked: List<ChartSlice>,
    )

    private data class MenuOptions(
        val months: List<YearMonth>,
        val years: List<Year>,
    )

    private val selection: Flow<Selection> = combine(
        selectedType,
        selectedPeriod,
        selectedDate,
        selectedMonth,
        selectedYear,
    ) { type, period, date, month, year ->
        Selection(type, period, date, month, year)
    }

    private val options: Flow<MenuOptions> =
        transactionRepository.observeEarliestDate().map { earliest ->
            val currentMonth = YearMonth.now()
            val startMonth = earliest
                ?.let { YearMonth.from(it) }
                ?.takeIf { !it.isAfter(currentMonth) }
                ?: currentMonth
            val months = generateSequence(startMonth) { it.plusMonths(1) }
                .takeWhile { !it.isAfter(currentMonth) }
                .toList()

            val currentYear = Year.now()
            val startYear = earliest
                ?.let { Year.from(it) }
                ?.takeIf { !it.isAfter(currentYear) }
                ?: currentYear
            val years = generateSequence(startYear) { it.plusYears(1) }
                .takeWhile { !it.isAfter(currentYear) }
                .toList()
            MenuOptions(months = months, years = years)
        }

    private data class SelectionData(
        val selection: Selection,
        val data: RangeData,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val selectionWithData: Flow<SelectionData> = selection.flatMapLatest { current ->
        val range = current.resolveRange()
        combine(
            transactionRepository.observeMonthSummary(range.start, range.endExclusive),
            transactionRepository.observeCategoryTotals(
                current.type,
                range.start,
                range.endExclusive,
            ),
        ) { summary, totals ->
            val total = if (current.type == TransactionType.EXPENSE) {
                summary.expensesMinor
            } else {
                summary.incomeMinor
            }
            SelectionData(
                selection = current,
                data = RangeData(
                    totalMinor = total,
                    slices = buildChartSlices(totals, total),
                    ranked = buildRankedSlices(totals, total),
                ),
            )
        }
    }

    val uiState: StateFlow<ChartUiState> = combine(selectionWithData, options) {
            selectionData,
            options,
        ->
        val selection = selectionData.selection
        ChartUiState(
            type = selection.type,
            period = selection.period,
            selectedDate = selection.date,
            selectedMonth = selection.month,
            selectedYear = selection.year,
            monthOptions = options.months,
            yearOptions = options.years,
            totalMinor = selectionData.data.totalMinor,
            slices = selectionData.data.slices,
            ranked = selectionData.data.ranked,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChartUiState(),
    )

    /** Switches between Expenses and Income. */
    fun onTypeSelected(type: TransactionType) {
        selectedType.value = type
    }

    /** Switches the period filter between Day, Month and Year. */
    fun onPeriodSelected(period: ChartPeriod) {
        selectedPeriod.value = period
    }

    /** Shows the day view for [date]; future dates are ignored. */
    fun onDateSelected(date: LocalDate) {
        if (date.isAfter(LocalDate.now())) return
        selectedDate.value = date
    }

    /** Moves the day selection one day earlier. */
    fun onPreviousDay() {
        selectedDate.update { it.minusDays(1) }
    }

    /** Moves the day selection one day later; never past today. */
    fun onNextDay() {
        selectedDate.update { current ->
            if (current.isBefore(LocalDate.now())) current.plusDays(1) else current
        }
    }

    /** Shows the month view for [month]; future months are ignored. */
    fun onMonthSelected(month: YearMonth) {
        if (month.isAfter(YearMonth.now())) return
        selectedMonth.value = month
    }

    /** Shows the year view for [year]; future years are ignored. */
    fun onYearSelected(year: Year) {
        if (year.isAfter(Year.now())) return
        selectedYear.value = year
    }
}
