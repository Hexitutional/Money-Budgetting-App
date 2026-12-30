package com.example.budget.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.budget.R
import com.example.budget.ui.theme.accentGradientBrush

/**
 * Shared 4x4 calculator keypad: digits, `+`, `-`, `.` and three caller-provided keys for the
 * top-right slot, the bottom-middle slot and the bottom-right (confirm) slot.
 */
@Composable
fun CalculatorKeypad(
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Char) -> Unit,
    modifier: Modifier = Modifier,
    topRightKey: @Composable RowScope.() -> Unit,
    bottomMiddleKey: @Composable RowScope.() -> Unit,
    bottomRightKey: @Composable RowScope.() -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KeypadRow {
            KeypadDigit(label = "7", onDigit = onDigit)
            KeypadDigit(label = "8", onDigit = onDigit)
            KeypadDigit(label = "9", onDigit = onDigit)
            topRightKey()
        }
        KeypadRow {
            KeypadDigit(label = "4", onDigit = onDigit)
            KeypadDigit(label = "5", onDigit = onDigit)
            KeypadDigit(label = "6", onDigit = onDigit)
            KeypadOperator(operator = '+', onOperator = onOperator)
        }
        KeypadRow {
            KeypadDigit(label = "1", onDigit = onDigit)
            KeypadDigit(label = "2", onDigit = onDigit)
            KeypadDigit(label = "3", onDigit = onDigit)
            KeypadOperator(operator = '-', onOperator = onOperator)
        }
        KeypadRow {
            KeypadLabelKey(label = ".", onClick = onDecimal)
            KeypadDigit(label = "0", onDigit = onDigit)
            bottomMiddleKey()
            bottomRightKey()
        }
    }
}

/** A row of four keypad slots. */
@Composable
private fun KeypadRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

@Composable
private fun RowScope.KeypadDigit(label: String, onDigit: (Char) -> Unit) {
    KeypadLabelKey(label = label, onClick = { onDigit(label.first()) })
}

@Composable
private fun RowScope.KeypadOperator(operator: Char, onOperator: (Char) -> Unit) {
    KeypadLabelKey(label = operator.toString(), onClick = { onOperator(operator) })
}

@Composable
private fun RowScope.KeypadLabelKey(label: String, onClick: () -> Unit) {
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

/** Backspace key: tap deletes one character, long-press clears the whole expression. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RowScope.KeypadBackspace(
    onBackspace: () -> Unit,
    onClear: () -> Unit,
) {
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

/** Clear key ("C") for dialog keypads. */
@Composable
fun RowScope.KeypadClear(onClear: () -> Unit) {
    KeypadLabelKey(label = stringResource(R.string.keypad_clear), onClick = onClear)
}

/** Primary confirm key (✓) with an enabled state and caller-supplied description. */
@Composable
fun RowScope.KeypadConfirm(
    enabled: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
) {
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
        color = Color.Transparent,
        contentColor = if (enabled) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) {
                        accentGradientBrush()
                    } else {
                        SolidColor(MaterialTheme.colorScheme.surfaceVariant)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = contentDescription,
            )
        }
    }
}
