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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.example.budget.ui.components.GradientButton
import com.example.budget.ui.components.MonthYearPickerDialog
import com.example.budget.ui.components.SoundEffect
import com.example.budget.ui.components.SoundEffects
import com.example.budget.ui.components.categoryIcon
import com.example.budget.ui.theme.BudgetTheme
import com.example.budget.ui.theme.categoryGradientBrush
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

/** Row height used for both day headers and entries so touch targets stay above 48dp. */
private val ListRowMinHeight = 48.dp

/** Home route: month selector, summary, date-grouped entries and expandable entry details. */
@Composable
fun HomeScreen(
    onEditEntry: (Long) -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(R.string.entry_deleted)
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(state.pendingUndo) {
        if (state.pendingUndo != null) {
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.onUndoDelete()
            } else {
                viewModel.onUndoDismissed()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        HomeContent(
            state = state,
            onMonthSelected = viewModel::onMonthSelected,
            onEntryToggle = viewModel::onEntryToggle,
            onEditEntry = onEditEntry,
            onDeleteEntry = viewModel::onDeleteEntry,
            onOpenCalendar = onOpenCalendar,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** Stateless Home screen content. */
@Composable
fun HomeContent(
    state: HomeUiState,
    onMonthSelected: (YearMonth) -> Unit,
    onEntryToggle: (Long) -> Unit,
    onEditEntry: (Long) -> Unit,
    onDeleteEntry: (Transaction) -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        HomeTopBar(onCalendarClick = onOpenCalendar)
        SummaryHeader(
            month = state.month,
            summary = state.summary,
            onMonthClick = {
                SoundEffects.play(SoundEffect.CLICK)
                showMonthPicker = true
            },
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
                expandedEntryId = state.expandedEntryId,
                onEntryToggle = onEntryToggle,
                onEditEntry = onEditEntry,
                onDeleteEntry = onDeleteEntry,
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
private fun HomeTopBar(onCalendarClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = {
                SoundEffects.play(SoundEffect.CLICK)
                onCalendarClick()
            },
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = stringResource(R.string.home_calendar_content_description),
            )
        }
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
                    .heightIn(min = ListRowMinHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        onClickLabel = stringResource(R.string.home_change_month),
                        role = Role.Button,
                        onClick = onMonthClick,
                    )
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
    expandedEntryId: Long?,
    onEntryToggle: (Long) -> Unit,
    onEditEntry: (Long) -> Unit,
    onDeleteEntry: (Transaction) -> Unit,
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
                    val transaction = item.transaction.transaction
                    EntryItem(
                        entry = item.transaction,
                        expanded = expandedEntryId == transaction.id,
                        onToggle = {
                            SoundEffects.play(SoundEffect.CLICK)
                            onEntryToggle(transaction.id)
                        },
                        onEdit = {
                            SoundEffects.play(SoundEffect.CLICK)
                            onEditEntry(transaction.id)
                        },
                        onDelete = {
                            SoundEffects.play(SoundEffect.CLICK)
                            onDeleteEntry(transaction)
                        },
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
    val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMM d", locale) }
    val weekdayFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEEE", locale) }
    val dateText = header.date.format(dateFormatter)
    val weekdayText = header.date.format(weekdayFormatter)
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
private fun EntryItem(
    entry: TransactionWithCategory,
    expanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val transaction = entry.transaction
    val category = entry.category
    val title = transaction.note.ifBlank { category.name }
    val signedMinor = if (transaction.type == TransactionType.EXPENSE) {
        -transaction.amountMinor
    } else {
        transaction.amountMinor
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(
                    onClickLabel = stringResource(
                        if (expanded) R.string.home_collapse_entry else R.string.home_expand_entry,
                    ),
                    onClick = onToggle,
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(categoryGradientBrush(Color(category.colorArgb))),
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
        if (expanded) {
            EntryDetails(
                entry = entry,
                signedMinor = signedMinor,
                onEdit = onEdit,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun EntryDetails(
    entry: TransactionWithCategory,
    signedMinor: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val transaction = entry.transaction
    val category = entry.category
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(categoryGradientBrush(Color(category.colorArgb))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = categoryIcon(category.iconKey),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            DetailRow(
                label = stringResource(R.string.home_detail_type),
                value = stringResource(
                    if (transaction.type == TransactionType.INCOME) {
                        R.string.entry_type_income
                    } else {
                        R.string.entry_type_expense
                    },
                ),
            )
            DetailRow(
                label = stringResource(R.string.home_detail_amount),
                value = formatAmount(signedMinor),
            )
            DetailRow(
                label = stringResource(R.string.home_detail_description),
                value = transaction.note.ifBlank {
                    stringResource(R.string.home_detail_no_description)
                },
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDelete) {
                    Text(
                        text = stringResource(R.string.home_action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                GradientButton(onClick = onEdit) {
                    Text(text = stringResource(R.string.home_action_edit))
                }
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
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
                onEntryToggle = {},
                onEditEntry = {},
                onDeleteEntry = {},
                onOpenCalendar = {},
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
                onEntryToggle = {},
                onEditEntry = {},
                onDeleteEntry = {},
                onOpenCalendar = {},
            )
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeExpandedPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            HomeContent(
                state = PreviewNormalState.copy(expandedEntryId = 1),
                onMonthSelected = {},
                onEntryToggle = {},
                onEditEntry = {},
                onDeleteEntry = {},
                onOpenCalendar = {},
            )
        }
    }
}
