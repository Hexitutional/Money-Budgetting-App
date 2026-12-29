package com.example.budget.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.budget.R
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle

private const val MIN_PICKER_YEAR = 1970

/** Dialog for picking any month from 1970 up to the current month. */
@Composable
fun MonthYearPickerDialog(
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
                        onClick = {
                            SoundEffects.play(SoundEffect.CLICK)
                            year -= 1
                        },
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
                        onClick = {
                            SoundEffects.play(SoundEffect.CLICK)
                            year += 1
                        },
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
                                onClick = {
                                    SoundEffects.play(SoundEffect.CLICK)
                                    onMonthSelected(month)
                                },
                                enabled = enabled,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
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
            TextButton(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onDismiss()
                },
                modifier = Modifier.padding(0.dp),
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}
