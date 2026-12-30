package com.example.budget.ui.balance

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.budget.R
import com.example.budget.domain.model.Category
import com.example.budget.domain.model.GainGoal
import com.example.budget.domain.model.Transaction
import com.example.budget.domain.model.TransactionType
import com.example.budget.domain.model.TransactionWithCategory
import com.example.budget.domain.money.formatAmount
import com.example.budget.ui.components.SoundEffect
import com.example.budget.ui.components.SoundEffects
import com.example.budget.ui.components.categoryIcon
import com.example.budget.ui.theme.BudgetTheme
import com.example.budget.ui.theme.categoryGradientBrush
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Goal detail route: progress plus the income entries that count toward the goal. */
@Composable
fun GoalDetailScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GoalDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    GoalDetailContent(
        state = state,
        onBack = onDone,
        modifier = modifier,
    )
}

/** Stateless goal detail content. */
@Composable
fun GoalDetailContent(
    state: GoalDetailUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { DateTimeFormatter.ofPattern("MMM d, yyyy", locale) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 4.dp, end = 16.dp),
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
                    contentDescription = stringResource(R.string.goal_detail_back),
                )
            }
            Text(
                text = state.goal?.name.orEmpty(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val goal = state.goal
        if (state.isLoading) return
        if (goal == null) return

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        ) {
            item(key = "summary") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.balance_goal_saved,
                                    formatAmount(state.savedMinor),
                                    formatAmount(goal.targetMinor),
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            if (state.isReached) {
                                ReachedBadge()
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        GoalProgressBar(progress = state.percent)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.balance_goal_income_source),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item(key = "income_header") {
                Text(
                    text = stringResource(R.string.goal_detail_income_entries),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                )
            }
            if (state.incomeEntries.isEmpty()) {
                item(key = "income_empty") {
                    Text(
                        text = stringResource(R.string.goal_detail_income_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            } else {
                items(
                    items = state.incomeEntries,
                    key = { entry -> entry.transaction.id },
                ) { entry ->
                    IncomeEntryRow(
                        entry = entry,
                        dateLabel = entry.transaction.date.format(dateFormatter),
                    )
                }
            }
        }
    }
}

@Composable
private fun IncomeEntryRow(
    entry: TransactionWithCategory,
    dateLabel: String,
) {
    val transaction = entry.transaction
    val category = entry.category
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.note.ifBlank { category.name },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = formatAmount(transaction.amountMinor),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

private val PreviewCategory = Category(
    id = 1,
    name = "Part-time",
    type = TransactionType.INCOME,
    iconKey = "part_time",
    colorArgb = 0xFF4DB6AC.toInt(),
    isPreset = true,
    sortOrder = 0,
    isArchived = false,
)

private val PreviewGoalState = GoalDetailUiState(
    goal = GainGoal(
        id = 1,
        name = "Laptop",
        targetMinor = 500_00L,
        createdAtMillis = 1,
        isArchived = false,
    ),
    savedMinor = 320_00L,
    incomeEntries = listOf(
        TransactionWithCategory(
            transaction = Transaction(
                id = 2,
                type = TransactionType.INCOME,
                amountMinor = 120_00L,
                categoryId = 1,
                note = "December side gig",
                date = LocalDate.of(2026, 12, 29),
                createdAtMillis = 2,
            ),
            category = PreviewCategory,
        ),
        TransactionWithCategory(
            transaction = Transaction(
                id = 1,
                type = TransactionType.INCOME,
                amountMinor = 200_00L,
                categoryId = 1,
                note = "",
                date = LocalDate.of(2026, 12, 10),
                createdAtMillis = 1,
            ),
            category = PreviewCategory,
        ),
    ),
    isLoading = false,
)

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GoalDetailPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            GoalDetailContent(
                state = PreviewGoalState,
                onBack = {},
            )
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun GoalDetailEmptyPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            GoalDetailContent(
                state = PreviewGoalState.copy(savedMinor = 0L, incomeEntries = emptyList()),
                onBack = {},
            )
        }
    }
}
