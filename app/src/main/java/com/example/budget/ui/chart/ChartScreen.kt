package com.example.budget.ui.chart

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.budget.R
import com.example.budget.domain.model.ChartPeriod
import com.example.budget.domain.model.ChartSlice
import com.example.budget.domain.model.TransactionType
import com.example.budget.domain.money.formatAmount
import com.example.budget.ui.components.SoundEffect
import com.example.budget.ui.components.SoundEffects
import com.example.budget.ui.components.categoryIcon
import com.example.budget.ui.theme.BudgetTheme
import com.example.budget.ui.theme.OnAccentDark
import com.example.budget.ui.theme.SegmentSelected
import com.example.budget.ui.theme.categoryGradientBrush
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MILLIS_PER_DAY = 86_400_000L
private const val DONUT_GAP_DEGREES = 2f

/** Chart route: donut chart, legend and ranked category list for the selected period. */
@Composable
fun ChartScreen(
    modifier: Modifier = Modifier,
    viewModel: ChartViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    ChartContent(
        state = state,
        onTypeSelected = viewModel::onTypeSelected,
        onPeriodSelected = viewModel::onPeriodSelected,
        onDateSelected = viewModel::onDateSelected,
        onPreviousDay = viewModel::onPreviousDay,
        onNextDay = viewModel::onNextDay,
        onMonthSelected = viewModel::onMonthSelected,
        onYearSelected = viewModel::onYearSelected,
        modifier = modifier,
    )
}

/** Stateless Chart screen content. */
@Composable
fun ChartContent(
    state: ChartUiState,
    onTypeSelected: (TransactionType) -> Unit,
    onPeriodSelected: (ChartPeriod) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onMonthSelected: (YearMonth) -> Unit,
    onYearSelected: (Year) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        ChartTypeSwitch(
            selectedType = state.type,
            onTypeSelected = onTypeSelected,
        )
        Spacer(modifier = Modifier.height(12.dp))
        PeriodChips(
            selectedPeriod = state.period,
            onPeriodSelected = onPeriodSelected,
        )
        Spacer(modifier = Modifier.height(12.dp))
        when (state.period) {
            ChartPeriod.DAY -> DaySelector(
                date = state.selectedDate,
                onPreviousDay = onPreviousDay,
                onNextDay = onNextDay,
                onDateClick = { showDatePicker = true },
            )
            ChartPeriod.MONTH -> PeriodStrip(
                labels = state.monthOptions.map { month ->
                    month.format(DateTimeFormatter.ofPattern("MMM yyyy", locale))
                },
                selectedIndex = state.monthOptions.indexOf(state.selectedMonth),
                onItemClick = { index -> onMonthSelected(state.monthOptions[index]) },
            )
            ChartPeriod.YEAR -> PeriodStrip(
                labels = state.yearOptions.map { it.value.toString() },
                selectedIndex = state.yearOptions.indexOf(state.selectedYear),
                onItemClick = { index -> onYearSelected(state.yearOptions[index]) },
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        when {
            state.isLoading -> Unit
            state.totalMinor <= 0L || state.slices.isEmpty() -> EmptyChartContent(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            else -> LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item(key = "chart_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            DonutChart(
                                slices = state.slices,
                                totalMinor = state.totalMinor,
                                type = state.type,
                                modifier = Modifier.size(156.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        ChartLegend(
                            slices = state.slices,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(key = "chart_gap") {
                    Spacer(modifier = Modifier.height(20.dp))
                }
                items(
                    items = state.ranked,
                    key = { slice -> slice.categoryId ?: slice.categoryName },
                ) { slice ->
                    RankedRow(slice = slice)
                }
            }
        }
    }

    if (showDatePicker) {
        ChartDatePickerDialog(
            selectedDate = state.selectedDate,
            onDateSelected = { date ->
                onDateSelected(date)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun ChartTypeSwitch(
    selectedType: TransactionType,
    onTypeSelected: (TransactionType) -> Unit,
) {
    val options = listOf(
        TransactionType.EXPENSE to R.string.chart_type_expenses,
        TransactionType.INCOME to R.string.chart_type_income,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(3.dp),
    ) {
        options.forEach { (type, labelRes) ->
            val selected = type == selectedType
            Surface(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onTypeSelected(type)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
                shape = RoundedCornerShape(21.dp),
                color = if (selected) SegmentSelected else Color.Transparent,
                contentColor = if (selected) {
                    OnAccentDark
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodChips(
    selectedPeriod: ChartPeriod,
    onPeriodSelected: (ChartPeriod) -> Unit,
) {
    val options = listOf(
        ChartPeriod.DAY to R.string.chart_period_day,
        ChartPeriod.MONTH to R.string.chart_period_month,
        ChartPeriod.YEAR to R.string.chart_period_year,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (period, labelRes) ->
            val selected = period == selectedPeriod
            FilterChip(
                selected = selected,
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onPeriodSelected(period)
                },
                label = { Text(text = stringResource(labelRes)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
private fun DaySelector(
    date: LocalDate,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onDateClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", locale) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        IconButton(
            onClick = {
                SoundEffects.play(SoundEffect.CLICK)
                onPreviousDay()
            },
        ) {
            Icon(
                imageVector = Icons.Outlined.ChevronLeft,
                contentDescription = stringResource(R.string.chart_previous_day),
            )
        }
        Surface(
            onClick = {
                SoundEffects.play(SoundEffect.CLICK)
                onDateClick()
            },
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                text = date.format(formatter),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        IconButton(
            onClick = {
                SoundEffects.play(SoundEffect.CLICK)
                onNextDay()
            },
            enabled = date.isBefore(LocalDate.now()),
        ) {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = stringResource(R.string.chart_next_day),
            )
        }
    }
}

@Composable
private fun PeriodStrip(
    labels: List<String>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(selectedIndex, labels.size) {
        if (selectedIndex >= 0) {
            listState.animateScrollToItem(index = maxOf(0, selectedIndex - 1))
        }
    }
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(items = labels) { index, label ->
            val selected = index == selectedIndex
            Surface(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onItemClick(index)
                },
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(16.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun DonutChart(
    slices: List<ChartSlice>,
    totalMinor: Long,
    type: TransactionType,
    modifier: Modifier = Modifier,
) {
    val typeLabel = stringResource(
        if (type == TransactionType.INCOME) R.string.chart_type_income else R.string.chart_type_expenses,
    )
    val description = stringResource(
        R.string.chart_donut_description,
        typeLabel,
        formatAmount(totalMinor),
    )
    Box(
        modifier = modifier.semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = size.minDimension * 0.18f
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset(
                x = (size.width - diameter) / 2f,
                y = (size.height - diameter) / 2f,
            )
            val arcSize = Size(diameter, diameter)
            val singleSlice = slices.size == 1
            var startAngle = -90f
            slices.forEach { slice ->
                val fullSweep = (slice.percent / 100.0 * 360.0).toFloat()
                val sweep = if (singleSlice) {
                    360f
                } else {
                    (fullSweep - DONUT_GAP_DEGREES).coerceAtLeast(0f)
                }
                if (sweep > 0f) {
                    drawArc(
                        brush = categoryGradientBrush(Color(slice.colorArgb)),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    )
                }
                startAngle += fullSweep
            }
        }
        Text(
            text = formatAmount(totalMinor),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 32.dp),
        )
    }
}

@Composable
private fun ChartLegend(
    slices: List<ChartSlice>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        slices.forEach { slice ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .border(width = 4.dp, color = Color(slice.colorArgb), shape = CircleShape),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (slice.isOther) {
                        stringResource(R.string.chart_other)
                    } else {
                        slice.categoryName
                    },
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = formatPercent(slice.percent),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RankedRow(slice: ChartSlice) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(categoryGradientBrush(Color(slice.colorArgb))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = categoryIcon(slice.iconKey),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = slice.categoryName,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatAmount(slice.amountMinor),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((slice.percent / 100.0).toFloat().coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(categoryGradientBrush(Color(slice.colorArgb))),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatPercent(slice.percent),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun EmptyChartContent(modifier: Modifier = Modifier) {
    val ringColor = MaterialTheme.colorScheme.outline
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(modifier = Modifier.size(120.dp)) {
            val strokeWidth = size.minDimension * 0.18f
            val diameter = size.minDimension - strokeWidth
            drawArc(
                color = ringColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f),
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.chart_empty),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
    }
}

private fun formatPercent(percent: Double): String = String.format(Locale.US, "%.2f%%", percent)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChartDatePickerDialog(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val today = LocalDate.now()
    val todayUtcMillis = today.toEpochDay() * MILLIS_PER_DAY
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = selectedDate.toEpochDay() * MILLIS_PER_DAY,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis <= todayUtcMillis

            override fun isSelectableYear(year: Int): Boolean = year <= today.year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    datePickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        if (!picked.isAfter(today)) {
                            onDateSelected(picked)
                        }
                    }
                },
            ) {
                Text(text = stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onDismiss()
                },
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(state = datePickerState)
    }
}

private val PreviewSlices = listOf(
    ChartSlice(1, "Food", "food", 0xFFFF6F61.toInt(), 6050, 60.29),
    ChartSlice(2, "Gas", "gas", 0xFFFFB300.toInt(), 2100, 20.93),
    ChartSlice(3, "Transport", "transport", 0xFF29B6F6.toInt(), 1200, 11.96),
    ChartSlice(null, "", "other", 0xFF9E9E9E.toInt(), 685, 6.82, isOther = true),
)

private val PreviewState = ChartUiState(
    type = TransactionType.EXPENSE,
    period = ChartPeriod.MONTH,
    selectedMonth = YearMonth.of(2026, 12),
    monthOptions = listOf(
        YearMonth.of(2026, 10),
        YearMonth.of(2026, 11),
        YearMonth.of(2026, 12),
    ),
    totalMinor = 10035,
    slices = PreviewSlices,
    ranked = PreviewSlices.filterNot { it.isOther },
    isLoading = false,
)

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ChartNormalPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            ChartContent(
                state = PreviewState,
                onTypeSelected = {},
                onPeriodSelected = {},
                onDateSelected = {},
                onPreviousDay = {},
                onNextDay = {},
                onMonthSelected = {},
                onYearSelected = {},
            )
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ChartEmptyPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            ChartContent(
                state = ChartUiState(
                    period = ChartPeriod.MONTH,
                    monthOptions = listOf(YearMonth.of(2026, 12)),
                    isLoading = false,
                ),
                onTypeSelected = {},
                onPeriodSelected = {},
                onDateSelected = {},
                onPreviousDay = {},
                onNextDay = {},
                onMonthSelected = {},
                onYearSelected = {},
            )
        }
    }
}
