package com.example.budget.ui.entry

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.budget.R
import com.example.budget.domain.model.Category
import com.example.budget.domain.model.TransactionType
import com.example.budget.domain.money.formatAmount
import com.example.budget.domain.money.formatExpression
import com.example.budget.ui.components.SoundEffect
import com.example.budget.ui.components.SoundEffects
import com.example.budget.ui.components.categoryIcon
import com.example.budget.ui.theme.BudgetTheme
import com.example.budget.ui.theme.OnAccentDark
import com.example.budget.ui.theme.SegmentSelected
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MILLIS_PER_DAY = 86_400_000L

private val EntryDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

/** Full-screen Entry route; adds a new entry or edits/deletes an existing one. */
@Composable
fun EntryScreen(
    onDone: () -> Unit,
    onAddCategory: (TransactionType) -> Unit,
    onEditCategory: (Long, TransactionType) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EntryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.isDone) {
        if (state.isDone) {
            SoundEffects.play(SoundEffect.DING)
            onDone()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        EntryContent(
            state = state,
            onCancel = onDone,
            onAddCategory = onAddCategory,
            onEditCategory = onEditCategory,
            onTypeSelected = viewModel::onTypeSelected,
            onCategorySelected = viewModel::onCategorySelected,
            onDigit = viewModel::onDigit,
            onDecimal = viewModel::onDecimal,
            onOperator = viewModel::onOperator,
            onBackspace = viewModel::onBackspace,
            onClear = viewModel::onClear,
            onDateSelected = viewModel::onDateSelected,
            onNoteChanged = viewModel::onNoteChanged,
            onConfirm = viewModel::onConfirmPressed,
            onDeleteConfirmed = viewModel::onDeleteConfirmed,
        )

        val snackbarHostState = remember { SnackbarHostState() }
        val deletedMessage = stringResource(R.string.entry_deleted)
        val undoLabel = stringResource(R.string.action_undo)
        LaunchedEffect(state.isDeleted) {
            if (state.isDeleted) {
                val result = snackbarHostState.showSnackbar(
                    message = deletedMessage,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Short,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.onUndoDelete()
                } else {
                    onDone()
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding(),
        )
    }
}

/** Stateless Entry screen content. */
@Composable
fun EntryContent(
    state: EntryUiState,
    onCancel: () -> Unit,
    onAddCategory: (TransactionType) -> Unit,
    onEditCategory: (Long, TransactionType) -> Unit,
    onTypeSelected: (TransactionType) -> Unit,
    onCategorySelected: (Long) -> Unit,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onNoteChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onDeleteConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val displayAmount = when {
        state.evaluatedMinor != null -> formatAmount(state.evaluatedMinor)
        state.expression.isEmpty() -> stringResource(R.string.entry_amount_default)
        else -> formatExpression(state.expression)
    }
    val today = LocalDate.now()
    val dateLabel = if (state.date == today) {
        stringResource(R.string.entry_date_today)
    } else {
        remember(state.date) { state.date.format(EntryDateFormatter) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        EntryTopBar(
            isEditing = state.isEditing,
            onCancel = onCancel,
            onDeleteClick = { showDeleteDialog = true },
        )
        EntryTypeSwitch(
            selectedType = state.type,
            onTypeSelected = onTypeSelected,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        CategoryGrid(
            categories = state.categories,
            selectedCategoryId = state.selectedCategoryId,
            type = state.type,
            onAddCategory = onAddCategory,
            onEditCategory = onEditCategory,
            onCategorySelected = onCategorySelected,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
        AmountDisplay(
            text = displayAmount,
            errorMessage = state.errorMessageRes?.let { stringResource(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
        )
        NoteField(
            value = state.note,
            onValueChange = onNoteChanged,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        EntryKeypad(
            dateLabel = dateLabel,
            canConfirm = state.canConfirm,
            onDigit = onDigit,
            onDecimal = onDecimal,
            onOperator = onOperator,
            onBackspace = onBackspace,
            onClear = onClear,
            onDateClick = { showDatePicker = true },
            onConfirm = onConfirm,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }

    if (showDatePicker) {
        EntryDatePickerDialog(
            selectedDate = state.date,
            onDateSelected = { date ->
                onDateSelected(date)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = stringResource(R.string.entry_delete_title)) },
            text = { Text(text = stringResource(R.string.entry_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        SoundEffects.play(SoundEffect.CLICK)
                        showDeleteDialog = false
                        onDeleteConfirmed()
                    },
                ) {
                    Text(text = stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        SoundEffects.play(SoundEffect.CLICK)
                        showDeleteDialog = false
                    },
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun EntryTopBar(
    isEditing: Boolean,
    onCancel: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 8.dp),
    ) {
        TextButton(
            onClick = {
                SoundEffects.play(SoundEffect.CLICK)
                onCancel()
            },
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            Text(text = stringResource(R.string.action_cancel))
        }
        Text(
            text = stringResource(
                if (isEditing) R.string.entry_title_edit else R.string.entry_title_add,
            ),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.align(Alignment.Center),
        )
        if (isEditing) {
            IconButton(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onDeleteClick()
                },
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                )
            }
        }
    }
}

@Composable
private fun EntryTypeSwitch(
    selectedType: TransactionType,
    onTypeSelected: (TransactionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        TransactionType.EXPENSE to R.string.entry_type_expense,
        TransactionType.INCOME to R.string.entry_type_income,
    )
    Row(
        modifier = modifier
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
private fun CategoryGrid(
    categories: List<Category>,
    selectedCategoryId: Long?,
    type: TransactionType,
    onAddCategory: (TransactionType) -> Unit,
    onEditCategory: (Long, TransactionType) -> Unit,
    onCategorySelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "add_category") {
            AddCategoryCell(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onAddCategory(type)
                },
            )
        }
        items(items = categories, key = { it.id }) { category ->
            CategoryCell(
                category = category,
                selected = category.id == selectedCategoryId,
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onCategorySelected(category.id)
                },
                onLongClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onEditCategory(category.id, type)
                },
            )
        }
    }
}

@Composable
private fun AddCategoryCell(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.category_add_content_description),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.category_add),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CategoryCell(
    category: Category,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = categoryIcon(category.iconKey),
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = category.name,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AmountDisplay(
    text: String,
    errorMessage: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(),
        )
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun NoteField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = { Text(text = stringResource(R.string.entry_note_placeholder)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
    )
}

@Composable
private fun EntryKeypad(
    dateLabel: String,
    canConfirm: Boolean,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onDateClick: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KeypadRow {
            DigitKey("7", onDigit)
            DigitKey("8", onDigit)
            DigitKey("9", onDigit)
            DateKey(label = dateLabel, onClick = onDateClick)
        }
        KeypadRow {
            DigitKey("4", onDigit)
            DigitKey("5", onDigit)
            DigitKey("6", onDigit)
            DigitKey("+", onClick = { onOperator('+') })
        }
        KeypadRow {
            DigitKey("1", onDigit)
            DigitKey("2", onDigit)
            DigitKey("3", onDigit)
            DigitKey("-", onClick = { onOperator('-') })
        }
        KeypadRow {
            DigitKey(".", onClick = onDecimal)
            DigitKey("0", onDigit)
            BackspaceKey(onBackspace = onBackspace, onClear = onClear)
            ConfirmKey(enabled = canConfirm, onClick = onConfirm)
        }
    }
}

@Composable
private fun KeypadRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

@Composable
private fun RowScope.DigitKey(label: String, onDigit: (Char) -> Unit) {
    DigitKey(label = label, onClick = { onDigit(label.first()) })
}

@Composable
private fun RowScope.DigitKey(label: String, onClick: () -> Unit) {
    Surface(
        onClick = {
            SoundEffects.play(SoundEffect.KEY)
            onClick()
        },
        modifier = Modifier
            .weight(1f)
            .height(54.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@Composable
private fun RowScope.DateKey(label: String, onClick: () -> Unit) {
    Surface(
        onClick = {
            SoundEffects.play(SoundEffect.KEY)
            onClick()
        },
        modifier = Modifier
            .weight(1f)
            .height(54.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.BackspaceKey(onBackspace: () -> Unit, onClear: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(
                onClick = {
                    SoundEffects.play(SoundEffect.KEY)
                    onBackspace()
                },
                onLongClick = {
                    SoundEffects.play(SoundEffect.KEY)
                    onClear()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Backspace,
            contentDescription = stringResource(R.string.entry_key_backspace),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun RowScope.ConfirmKey(enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = {
            SoundEffects.play(SoundEffect.KEY)
            onClick()
        },
        enabled = enabled,
        modifier = Modifier
            .weight(1f)
            .height(54.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = stringResource(R.string.entry_action_confirm),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryDatePickerDialog(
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

private val PreviewCategories = listOf(
    Category(1, "Food", TransactionType.EXPENSE, "food", 0xFFFF6F61.toInt(), true, 0, false),
    Category(2, "Gas", TransactionType.EXPENSE, "gas", 0xFFFFB300.toInt(), true, 1, false),
    Category(3, "Transport", TransactionType.EXPENSE, "transport", 0xFF29B6F6.toInt(), true, 2, false),
    Category(4, "Shopping", TransactionType.EXPENSE, "shopping", 0xFFAB47BC.toInt(), true, 3, false),
    Category(5, "Phone", TransactionType.EXPENSE, "phone", 0xFF00BFA5.toInt(), true, 4, false),
    Category(6, "Bills", TransactionType.EXPENSE, "bills", 0xFFE53935.toInt(), true, 5, false),
    Category(7, "Entertainment", TransactionType.EXPENSE, "entertainment", 0xFFEC407A.toInt(), true, 6, false),
    Category(8, "Other", TransactionType.EXPENSE, "other", 0xFFBDBDBD.toInt(), true, 7, false),
)

@Preview(showBackground = true)
@Composable
private fun EntryContentAddPreview() {
    BudgetTheme {
        EntryContent(
            state = EntryUiState(
                categories = PreviewCategories,
                selectedCategoryId = 1,
                expression = "12.5+3",
                date = LocalDate.of(2026, 12, 29),
                note = "Lunch with team",
            ),
            onCancel = {},
            onAddCategory = {},
            onEditCategory = { _, _ -> },
            onTypeSelected = {},
            onCategorySelected = {},
            onDigit = {},
            onDecimal = {},
            onOperator = {},
            onBackspace = {},
            onClear = {},
            onDateSelected = {},
            onNoteChanged = {},
            onConfirm = {},
            onDeleteConfirmed = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EntryContentEditPreview() {
    BudgetTheme {
        EntryContent(
            state = EntryUiState(
                isEditing = true,
                categories = PreviewCategories,
                selectedCategoryId = 2,
                expression = "45",
                evaluatedMinor = -300L,
                date = LocalDate.of(2026, 12, 27),
                note = "",
                errorMessageRes = R.string.entry_error_amount_positive,
            ),
            onCancel = {},
            onAddCategory = {},
            onEditCategory = { _, _ -> },
            onTypeSelected = {},
            onCategorySelected = {},
            onDigit = {},
            onDecimal = {},
            onOperator = {},
            onBackspace = {},
            onClear = {},
            onDateSelected = {},
            onNoteChanged = {},
            onConfirm = {},
            onDeleteConfirmed = {},
        )
    }
}
