package com.example.budget.ui.balance

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.budget.R
import com.example.budget.domain.money.formatExpression
import com.example.budget.ui.components.CalculatorKeypad
import com.example.budget.ui.components.KeypadBackspace
import com.example.budget.ui.components.KeypadClear
import com.example.budget.ui.components.KeypadConfirm
import com.example.budget.ui.components.SoundEffect
import com.example.budget.ui.components.SoundEffects
import com.example.budget.ui.theme.BudgetTheme

/** Full-screen New goal route styled like the Entry calculator screen. */
@Composable
fun NewGoalScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NewGoalViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.isDone) {
        if (state.isDone) {
            SoundEffects.play(SoundEffect.DING)
            onDone()
        }
    }

    NewGoalContent(
        state = state,
        onCancel = onDone,
        onNameChanged = viewModel::onNameChanged,
        onDigit = viewModel::onDigit,
        onDecimal = viewModel::onDecimal,
        onOperator = viewModel::onOperator,
        onBackspace = viewModel::onBackspace,
        onClear = viewModel::onClear,
        onConfirm = viewModel::onConfirm,
        modifier = modifier,
    )
}

/** Stateless New goal content mirroring the Entry screen layout and colours. */
@Composable
fun NewGoalContent(
    state: NewGoalUiState,
    onCancel: () -> Unit,
    onNameChanged: (String) -> Unit,
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayAmount = if (state.expression.isEmpty()) {
        stringResource(R.string.entry_amount_default)
    } else {
        formatExpression(state.expression)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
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
                text = stringResource(R.string.goal_new_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        OutlinedTextField(
            value = state.name,
            onValueChange = onNameChanged,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text(text = stringResource(R.string.goal_new_name_label)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(modifier = Modifier.weight(1f))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = stringResource(R.string.goal_new_target_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = displayAmount,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        CalculatorKeypad(
            onDigit = onDigit,
            onDecimal = onDecimal,
            onOperator = onOperator,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            topRightKey = {
                KeypadBackspace(onBackspace = onBackspace, onClear = onClear)
            },
            bottomMiddleKey = {
                KeypadClear(onClear = onClear)
            },
            bottomRightKey = {
                KeypadConfirm(
                    enabled = state.canSave,
                    onClick = onConfirm,
                    contentDescription = stringResource(R.string.action_save),
                )
            },
        )
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NewGoalEmptyPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            NewGoalContent(
                state = NewGoalUiState(),
                onCancel = {},
                onNameChanged = {},
                onDigit = {},
                onDecimal = {},
                onOperator = {},
                onBackspace = {},
                onClear = {},
                onConfirm = {},
            )
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NewGoalFilledPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            NewGoalContent(
                state = NewGoalUiState(name = "Laptop", expression = "500"),
                onCancel = {},
                onNameChanged = {},
                onDigit = {},
                onDecimal = {},
                onOperator = {},
                onBackspace = {},
                onClear = {},
                onConfirm = {},
            )
        }
    }
}
