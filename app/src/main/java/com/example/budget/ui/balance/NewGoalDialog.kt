package com.example.budget.ui.balance

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.budget.R
import com.example.budget.domain.money.formatExpression
import com.example.budget.domain.usecase.CalculatorEvaluator
import com.example.budget.domain.usecase.CalculatorInput
import com.example.budget.ui.components.CalculatorKeypad
import com.example.budget.ui.components.KeypadBackspace
import com.example.budget.ui.components.KeypadClear
import com.example.budget.ui.components.KeypadConfirm
import com.example.budget.ui.components.SoundEffect
import com.example.budget.ui.components.SoundEffects

private const val GOAL_NAME_MAX_LENGTH = 40

/** Dialog for creating a gain goal with a name and target amount entered on the keypad. */
@Composable
fun NewGoalDialog(
    onSave: (name: String, targetMinor: Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var expression by rememberSaveable { mutableStateOf("") }
    val targetMinor = CalculatorEvaluator.evaluateMinor(expression) ?: 0L
    val canSave = name.isNotBlank() && targetMinor > 0L
    val displayAmount = if (expression.isEmpty()) {
        stringResource(R.string.entry_amount_default)
    } else {
        formatExpression(expression)
    }

    fun clearExpression() {
        expression = CalculatorInput.clear()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = stringResource(R.string.goal_new_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { input -> name = input.take(GOAL_NAME_MAX_LENGTH) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(R.string.goal_new_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.goal_new_target_label),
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
                CalculatorKeypad(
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
                                if (canSave) onSave(name.trim(), targetMinor)
                            },
                            contentDescription = stringResource(R.string.action_save),
                        )
                    },
                )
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
}
