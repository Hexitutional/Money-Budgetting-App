package com.example.budget.ui.balance

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.budget.R
import com.example.budget.domain.model.Category
import com.example.budget.domain.money.formatAmountPlain
import com.example.budget.domain.money.formatExpression
import com.example.budget.domain.usecase.CalculatorEvaluator
import com.example.budget.domain.usecase.CalculatorInput
import com.example.budget.ui.components.FutureBlockingDatePickerDialog
import com.example.budget.ui.components.KeypadBackspace
import com.example.budget.ui.components.KeypadClear
import com.example.budget.ui.components.KeypadConfirm
import com.example.budget.ui.components.SoundEffect
import com.example.budget.ui.components.SoundEffects
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Dialog for adding or editing a goal contribution.
 *
 * When [showIncomeOption] is true the "Also record as income" switch and income category picker
 * are offered; [incomeCategories] supplies the options. In edit mode the switch is hidden and
 * [onSave] receives zero/false income values.
 */
@Composable
fun ContributionDialog(
    title: String,
    showIncomeOption: Boolean,
    incomeCategories: List<Category>,
    onSave: (
        amountMinor: Long,
        date: LocalDate,
        note: String,
        alsoRecordAsIncome: Boolean,
        incomeCategoryId: Long?,
    ) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialAmountMinor: Long? = null,
    initialDate: LocalDate = LocalDate.now(),
    initialNote: String = "",
) {
    var expression by rememberSaveable {
        mutableStateOf(initialAmountMinor?.let { formatAmountPlain(it) } ?: "")
    }
    var dateEpochDay by rememberSaveable { mutableLongStateOf(initialDate.toEpochDay()) }
    var note by rememberSaveable { mutableStateOf(initialNote) }
    var alsoRecordAsIncome by rememberSaveable { mutableStateOf(false) }
    var selectedCategoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    val amountMinor = CalculatorEvaluator.evaluateMinor(expression) ?: 0L
    val needsCategory = showIncomeOption && alsoRecordAsIncome
    val canSave = amountMinor > 0L && (!needsCategory || selectedCategoryId != null)
    val displayAmount = if (expression.isEmpty()) {
        stringResource(R.string.entry_amount_default)
    } else {
        formatExpression(expression)
    }
    val date = LocalDate.ofEpochDay(dateEpochDay)
    val locale = LocalConfiguration.current.locales[0]
    val dateLabel = if (date == LocalDate.now()) {
        stringResource(R.string.entry_date_today)
    } else {
        date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", locale))
    }

    fun clearExpression() {
        expression = CalculatorInput.clear()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.goal_contribution_amount_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = displayAmount,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                com.example.budget.ui.components.CalculatorKeypad(
                    onDigit = { digit -> expression = CalculatorInput.appendDigit(expression, digit) },
                    onDecimal = { expression = CalculatorInput.appendDecimal(expression) },
                    onOperator = { operator -> expression = CalculatorInput.appendOperator(expression, operator) },
                    modifier = Modifier.fillMaxWidth(),
                    topRightKey = {
                        KeypadBackspace(
                            onBackspace = { expression = CalculatorInput.backspace(expression) },
                            onClear = ::clearExpression,
                        )
                    },
                    bottomMiddleKey = { KeypadClear(onClear = ::clearExpression) },
                    bottomRightKey = {
                        KeypadConfirm(
                            enabled = canSave,
                            onClick = {
                                if (canSave) {
                                    onSave(
                                        amountMinor,
                                        date,
                                        note.trim(),
                                        needsCategory,
                                        selectedCategoryId.takeIf { needsCategory },
                                    )
                                }
                            },
                            contentDescription = stringResource(R.string.action_save),
                        )
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.goal_contribution_date_label),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            SoundEffects.play(SoundEffect.CLICK)
                            showDatePicker = true
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = dateLabel)
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(R.string.goal_contribution_note_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
                if (showIncomeOption) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.goal_contribution_income_switch),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = alsoRecordAsIncome,
                            onCheckedChange = { checked ->
                                SoundEffects.play(SoundEffect.CLICK)
                                alsoRecordAsIncome = checked
                                if (!checked) selectedCategoryId = null
                            },
                        )
                    }
                    if (alsoRecordAsIncome) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.goal_contribution_income_category),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            incomeCategories.forEach { category ->
                                val selected = category.id == selectedCategoryId
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        SoundEffects.play(SoundEffect.CLICK)
                                        selectedCategoryId = category.id
                                    },
                                    label = { Text(text = category.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                )
                            }
                        }
                        if (selectedCategoryId == null) {
                            Text(
                                text = stringResource(R.string.goal_contribution_error_category),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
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
    )

    if (showDatePicker) {
        FutureBlockingDatePickerDialog(
            selectedDate = date,
            onDateSelected = { picked ->
                dateEpochDay = picked.toEpochDay()
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}
