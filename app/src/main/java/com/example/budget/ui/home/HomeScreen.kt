package com.example.budget.ui.home

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.budget.R
import com.example.budget.domain.model.Category
import com.example.budget.domain.model.HomeListItem
import com.example.budget.domain.model.MonthSummary
import com.example.budget.domain.model.Transaction
import com.example.budget.domain.model.TransactionType
import com.example.budget.domain.model.TransactionWithCategory
import com.example.budget.domain.money.formatAmount
import com.example.budget.ui.components.categoryIcon
import com.example.budget.ui.theme.BudgetTheme
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

private const val MIN_PICKER_YEAR = 1970

/** Row height used for both day headers and entries so touch targets stay above 48dp. */
private val ListRowMinHeight = 48.dp

/** Home route: month selector, monthly summary and date-grouped entries. */
@Composable
fun HomeScreen(
    onEntryClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    HomeContent(
        state = state,
        onMonthSelected = viewModel::onMonthSelected,
        onEntryClick = onEntryClick,
        modifier = modifier,
    )
}

/** Stateless Home screen content. */
@Composable
fun HomeContent(
    state: HomeUiState,
    onMonthSelected: (YearMonth) -> Unit,
    onEntryClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        HomeTopBar()
        SummaryHeader(
            month = state.month,
            summary = state.summary,
            onMonthClick = { showMonthPicker = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        when {
            state.isLoading -> Unit
            state.items.isEmpty() -> EmptyHomeContent(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
            else -> HomeList(
                items = state.items,
                onEntryClick = onEntryClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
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
private fun HomeTopBar() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.CenterStart),
        )
    }
}

@Composable
private fun SummaryHeader(
    month: YearMonth,
    summary: MonthSummary,
    onMonthClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onMonthClick)
                    .padding(vertical = 4.dp),
            ) {
                Text(
                    text = month.year.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = month.month.getDisplayName(TextStyle.SHORT, locale),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = stringResource(R.string.home_change_month),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.outline),
            )
            Spacer(modifier = Modifier.width(12.dp))
            SummaryColumn(
                label = stringResource(R.string.home_summary_expenses),
                amount = formatAmount(summary.expensesMinor),
                modifier = Modifier.weight(1f),
            )
            SummaryColumn(
                label = stringResource(R.string.home_summary_income),
                amount = formatAmount(summary.incomeMinor),
                modifier = Modifier.weight(1f),
            )
            SummaryColumn(
                label = stringResource(R.string.home_summary_balance),
                amount = formatAmount(summary.netMinor),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SummaryColumn(
    label: String,
    amount: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(start = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = amount,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeList(
    items: List<HomeListItem>,
    onEntryClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        itemsIndexed(
            items = items,
            key = { index, item ->
                when (item) {
                    is HomeListItem.DayHeader -> "header-$index-${item.date.toEpochDay()}"
                    is HomeListItem.Entry -> "entry-${item.transaction.transaction.id}"
                }
            },
        ) { index, item ->
            when (item) {
                is HomeListItem.DayHeader -> DayHeaderRow(item)
                is HomeListItem.Entry -> {
                    EntryRow(
                        entry = item.transaction,
                        onClick = { onEntryClick(item.transaction.transaction.id) },
                    )
                    if (items.getOrNull(index + 1) is HomeListItem.Entry) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeaderRow(header: HomeListItem.DayHeader) {
    val locale = LocalConfiguration.current.locales[0]
    val dateText = header.date.format(DateTimeFormatter.ofPattern("MMM d", locale))
    val weekdayText = header.date.format(DateTimeFormatter.ofPattern("EEEE", locale))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ListRowMinHeight)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.home_day_header, dateText, weekdayText),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (header.expensesMinor != 0L) {
            Text(
                text = stringResource(R.string.home_day_expenses, formatAmount(header.expensesMinor)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (header.expensesMinor != 0L && header.incomeMinor != 0L) {
            Spacer(modifier = Modifier.width(8.dp))
        }
        if (header.incomeMinor != 0L) {
            Text(
                text = stringResource(R.string.home_day_income, formatAmount(header.incomeMinor)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EntryRow(
    entry: TransactionWithCategory,
    onClick: () -> Unit,
) {
    val transaction = entry.transaction
    val category = entry.category
    val title = transaction.note.ifBlank { category.name }
    val signedMinor = if (transaction.type == TransactionType.EXPENSE) {
        -transaction.amountMinor
    } else {
        transaction.amountMinor
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(category.colorArgb)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = categoryIcon(category.iconKey),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = formatAmount(signedMinor),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyHomeContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.home_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun MonthYearPickerDialog(
    selectedMonth: YearMonth,
    onMonthSelected: (YearMonth) -> Unit,
    onDismiss: () -> Unit,
) {
    val currentMonth = YearMonth.now()
    val locale = LocalConfiguration.current.locales[0]
    var year by rememberSaveable { mutableIntStateOf(selectedMonth.year) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.home_month_picker_title)) },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = { year -= 1 },
                        enabled = year > MIN_PICKER_YEAR,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = stringResource(R.string.home_prev_year),
                        )
                    }
                    Text(
                        text = year.toString(),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(
                        onClick = { year += 1 },
                        enabled = year < currentMonth.year,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = stringResource(R.string.home_next_year),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                for (row in 0 until 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (column in 0 until 4) {
                            val monthNumber = row * 4 + column + 1
                            val month = YearMonth.of(year, Month.of(monthNumber))
                            val selected = month == selectedMonth
                            val enabled = !month.isAfter(currentMonth)
                            Surface(
                                onClick = { onMonthSelected(month) },
                                enabled = enabled,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(ListRowMinHeight),
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                },
                                contentColor = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary
                                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = month.month.getDisplayName(TextStyle.SHORT, locale),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

private val PreviewFood = Category(
    id = 1,
    name = "Food",
    type = TransactionType.EXPENSE,
    iconKey = "food",
    colorArgb = 0xFFFF6F61.toInt(),
    isPreset = true,
    sortOrder = 0,
    isArchived = false,
)

private val PreviewPartTime = Category(
    id = 2,
    name = "Part-time",
    type = TransactionType.INCOME,
    iconKey = "part_time",
    colorArgb = 0xFF66BB6A.toInt(),
    isPreset = true,
    sortOrder = 0,
    isArchived = false,
)

private val PreviewNormalState = HomeUiState(
    month = YearMonth.of(2026, 12),
    summary = MonthSummary(incomeMinor = 18600, expensesMinor = 1920),
    items = listOf(
        HomeListItem.DayHeader(
            date = LocalDate.of(2026, 12, 29),
            expensesMinor = 1500,
            incomeMinor = 18600,
        ),
        HomeListItem.Entry(
            TransactionWithCategory(
                transaction = Transaction(
                    id = 1,
                    type = TransactionType.EXPENSE,
                    amountMinor = 1500,
                    categoryId = 1,
                    note = "Lunch with team",
                    date = LocalDate.of(2026, 12, 29),
                    createdAtMillis = 2,
                ),
                category = PreviewFood,
            ),
        ),
        HomeListItem.Entry(
            TransactionWithCategory(
                transaction = Transaction(
                    id = 2,
                    type = TransactionType.INCOME,
                    amountMinor = 18600,
                    categoryId = 2,
                    note = "",
                    date = LocalDate.of(2026, 12, 29),
                    createdAtMillis = 1,
                ),
                category = PreviewPartTime,
            ),
        ),
        HomeListItem.DayHeader(
            date = LocalDate.of(2026, 12, 27),
            expensesMinor = 420,
            incomeMinor = 0,
        ),
        HomeListItem.Entry(
            TransactionWithCategory(
                transaction = Transaction(
                    id = 3,
                    type = TransactionType.EXPENSE,
                    amountMinor = 420,
                    categoryId = 1,
                    note = "A very long note that wraps onto a second line and then gets truncated",
                    date = LocalDate.of(2026, 12, 27),
                    createdAtMillis = 1,
                ),
                category = PreviewFood,
            ),
        ),
    ),
    isLoading = false,
)

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeEmptyPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            HomeContent(
                state = HomeUiState(
                    month = YearMonth.of(2026, 12),
                    isLoading = false,
                ),
                onMonthSelected = {},
                onEntryClick = {},
            )
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeNormalPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            HomeContent(
                state = PreviewNormalState,
                onMonthSelected = {},
                onEntryClick = {},
            )
        }
    }
}
