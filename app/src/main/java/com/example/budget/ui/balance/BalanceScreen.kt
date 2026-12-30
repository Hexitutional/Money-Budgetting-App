package com.example.budget.ui.balance

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.budget.R
import com.example.budget.domain.model.GainGoal
import com.example.budget.domain.model.MonthBalance
import com.example.budget.domain.money.formatAmount
import com.example.budget.ui.components.SoundEffect
import com.example.budget.ui.components.SoundEffects
import com.example.budget.ui.theme.BudgetTheme
import com.example.budget.ui.theme.accentGradientBrush
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** Balance route: all-time balance, month history with running totals and gain goals. */
@Composable
fun BalanceScreen(
    onMonthClick: (YearMonth) -> Unit,
    onGoalClick: (Long) -> Unit,
    onNewGoalClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BalanceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    BalanceContent(
        state = state,
        onMonthClick = onMonthClick,
        onGoalClick = onGoalClick,
        onNewGoalClick = onNewGoalClick,
        modifier = modifier,
    )
}

/** Stateless Balance screen content. */
@Composable
fun BalanceContent(
    state: BalanceUiState,
    onMonthClick: (YearMonth) -> Unit,
    onGoalClick: (Long) -> Unit,
    onNewGoalClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val monthFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMM yyyy", locale) }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.balance_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.CenterStart),
            )
        }
        if (state.isLoading) return
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "total") {
                TotalBalanceCard(totalMinor = state.totalBalanceMinor)
            }
            item(key = "history_header") {
                SectionHeader(text = stringResource(R.string.balance_month_history))
            }
            if (state.monthHistory.isEmpty()) {
                item(key = "history_empty") {
                    EmptySectionText(text = stringResource(R.string.balance_history_empty))
                }
            } else {
                items(
                    items = state.monthHistory,
                    key = { month -> "month-${month.yearMonth}" },
                ) { month ->
                    MonthRow(
                        month = month,
                        monthLabel = month.yearMonth.format(monthFormatter),
                        onClick = {
                            SoundEffects.play(SoundEffect.CLICK)
                            onMonthClick(month.yearMonth)
                        },
                    )
                }
            }
            item(key = "goals_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionHeader(
                        text = stringResource(R.string.balance_goals_title),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            SoundEffects.play(SoundEffect.CLICK)
                            onNewGoalClick()
                        },
                    ) {
                        Text(text = stringResource(R.string.balance_new_goal))
                    }
                }
            }
            if (state.goals.isEmpty()) {
                item(key = "goals_empty") {
                    EmptySectionText(text = stringResource(R.string.balance_goals_empty))
                }
            } else {
                items(
                    items = state.goals,
                    key = { progress -> "goal-${progress.goal.id}" },
                ) { progress ->
                    GoalCard(
                        progress = progress,
                        onClick = {
                            SoundEffects.play(SoundEffect.CLICK)
                            onGoalClick(progress.goal.id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TotalBalanceCard(totalMinor: Long) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.balance_total_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = formatAmount(totalMinor),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun EmptySectionText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthRow(
    month: MonthBalance,
    monthLabel: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.balance_month_running_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatAmount(month.runningBalanceMinor),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(
                        R.string.balance_month_income,
                        formatAmount(month.incomeMinor),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.balance_month_expenses,
                        formatAmount(month.expensesMinor),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.balance_month_net,
                        formatAmount(month.netMinor),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GoalCard(
    progress: GoalProgress,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = progress.goal.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (progress.isReached) {
                    ReachedBadge()
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            GoalProgressBar(progress = progress.percent)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    R.string.balance_goal_saved,
                    formatAmount(progress.savedMinor),
                    formatAmount(progress.goal.targetMinor),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.balance_goal_income_source),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun ReachedBadge() {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primary,
    ) {
        Text(
            text = stringResource(R.string.balance_goal_reached),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun GoalProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(accentGradientBrush()),
        )
    }
}

private val PreviewGoals = listOf(
    GoalProgress(
        goal = GainGoal(
            id = 1,
            name = "Laptop",
            targetMinor = 500_00L,
            createdAtMillis = 2,
            isArchived = false,
        ),
        savedMinor = 320_00L,
        percent = 0.64f,
        isReached = false,
    ),
    GoalProgress(
        goal = GainGoal(
            id = 2,
            name = "Emergency fund",
            targetMinor = 250_00L,
            createdAtMillis = 1,
            isArchived = false,
        ),
        savedMinor = 320_00L,
        percent = 1f,
        isReached = true,
    ),
)

private val PreviewBalanceState = BalanceUiState(
    totalBalanceMinor = 166_80L,
    monthHistory = listOf(
        MonthBalance(YearMonth.of(2026, 12), 186_00L, 19_20L, 166_80L, 166_80L),
        MonthBalance(YearMonth.of(2026, 11), 100_00L, 150_00L, -50_00L, 0L),
    ),
    goals = PreviewGoals,
    isLoading = false,
)

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BalanceNormalPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            BalanceContent(
                state = PreviewBalanceState,
                onMonthClick = {},
                onGoalClick = {},
                onNewGoalClick = {},
            )
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BalanceLongGoalPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            BalanceContent(
                state = PreviewBalanceState.copy(
                    goals = listOf(
                        PreviewGoals.first().copy(
                            goal = PreviewGoals.first().goal.copy(
                                name = "Emergency fund for a new laptop and a short trip abroad",
                                targetMinor = 12_000_00L,
                            ),
                        ),
                    ),
                ),
                onMonthClick = {},
                onGoalClick = {},
                onNewGoalClick = {},
            )
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BalanceEmptyPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            BalanceContent(
                state = BalanceUiState(isLoading = false),
                onMonthClick = {},
                onGoalClick = {},
                onNewGoalClick = {},
            )
        }
    }
}
