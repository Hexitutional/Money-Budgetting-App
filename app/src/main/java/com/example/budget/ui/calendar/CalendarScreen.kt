package com.example.budget.ui.calendar

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.budget.R
import com.example.budget.domain.model.DailyTotals
import com.example.budget.domain.money.formatAmount
import com.example.budget.domain.usecase.buildMonthCells
import com.example.budget.ui.components.MonthYearPickerDialog
import com.example.budget.ui.components.SoundEffect
import com.example.budget.ui.components.SoundEffects
import com.example.budget.ui.theme.BudgetTheme
import com.example.budget.ui.theme.LocalAmountColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.WeekFields

private val CalendarCellHeight = 68.dp

/** Full-screen calendar showing per-day income and expenses for one month. */
@Composable
fun CalendarScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    CalendarContent(
        state = state,
        onBack = onDone,
        onPreviousMonth = viewModel::onPreviousMonth,
        onNextMonth = viewModel::onNextMonth,
        onMonthSelected = viewModel::onMonthSelected,
        modifier = modifier,
    )
}

/** Stateless calendar content. */
@Composable
fun CalendarContent(
    state: CalendarUiState,
    onBack: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMonthSelected: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
    val currentMonth = YearMonth.now()
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onBack()
                },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.calendar_back),
                )
            }
            Text(
                text = stringResource(R.string.calendar_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onPreviousMonth()
                },
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronLeft,
                    contentDescription = stringResource(R.string.calendar_prev_month),
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        SoundEffects.play(SoundEffect.CLICK)
                        showMonthPicker = true
                    }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${state.month.month.getDisplayName(TextStyle.FULL, locale)} ${state.month.year}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = stringResource(R.string.calendar_change_month),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onNextMonth()
                },
                enabled = state.month.isBefore(currentMonth),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.calendar_next_month),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            for (offset in 0 until 7) {
                val dayOfWeek = firstDayOfWeek.plus(offset.toLong())
                Text(
                    text = dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val cells = buildMonthCells(state.month, firstDayOfWeek).let { base ->
            val remainder = base.size % 7
            if (remainder == 0) base else base + List(7 - remainder) { null }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
        ) {
            cells.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        DayCell(
                            day = day,
                            totals = day?.let { state.dailyTotals[it] },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(7 - week.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            if (!state.isLoading && state.dailyTotals.isEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.home_empty_title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }
        }
    }

    if (showMonthPicker) {
        MonthYearPickerDialog(
            selectedMonth = state.month,
            onMonthSelected = { month ->
                onMonthSelected(month)
                showMonthPicker = false
            },
            onDismiss = { showMonthPicker = false },
        )
    }
}

@Composable
private fun DayCell(
    day: LocalDate?,
    totals: DailyTotals?,
    modifier: Modifier = Modifier,
) {
    val amountColors = LocalAmountColors.current
    Column(
        modifier = modifier
            .height(CalendarCellHeight)
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (totals != null && (totals.expensesMinor != 0L || totals.incomeMinor != 0L)) {
                    MaterialTheme.colorScheme.surface
                } else {
                    Color.Transparent
                },
            )
            .padding(horizontal = 3.dp, vertical = 4.dp),
    ) {
        if (day != null) {
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            if (totals != null && totals.expensesMinor != 0L) {
                Text(
                    text = formatAmount(-totals.expensesMinor),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                    color = amountColors.expense,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (totals != null && totals.incomeMinor != 0L) {
                Text(
                    text = formatAmount(totals.incomeMinor),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                    color = amountColors.income,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CalendarNormalPreview() {
    val month = YearMonth.of(2026, 12)
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            CalendarContent(
                state = CalendarUiState(
                    month = month,
                    dailyTotals = mapOf(
                        month.atDay(29) to DailyTotals(month.atDay(29), 1500, 18600),
                        month.atDay(27) to DailyTotals(month.atDay(27), 420, 0),
                        month.atDay(2) to DailyTotals(month.atDay(2), 0, 7500),
                    ),
                    isLoading = false,
                ),
                onBack = {},
                onPreviousMonth = {},
                onNextMonth = {},
                onMonthSelected = {},
            )
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CalendarEmptyPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            CalendarContent(
                state = CalendarUiState(
                    month = YearMonth.of(2026, 2),
                    isLoading = false,
                ),
                onBack = {},
                onPreviousMonth = {},
                onNextMonth = {},
                onMonthSelected = {},
            )
        }
    }
}
