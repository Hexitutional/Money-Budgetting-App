package com.example.budget.ui.balance

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.budget.R
import com.example.budget.domain.model.GainGoal
import com.example.budget.domain.model.GoalContribution
import com.example.budget.domain.money.formatAmount
import com.example.budget.ui.components.SoundEffect
import com.example.budget.ui.components.SoundEffects
import com.example.budget.ui.theme.BudgetTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Goal detail route: progress plus the goal's contributions with edit and delete. */
@Composable
fun GoalDetailScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GoalDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(R.string.goal_contribution_deleted)
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(state.pendingUndo) {
        if (state.pendingUndo != null) {
            val result = snackbarHostState.showSnackbar(
                message = deletedMessage,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete()
            } else {
                viewModel.dismissUndo()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        GoalDetailContent(
            state = state,
            onBack = onDone,
            onUpdateContribution = viewModel::updateContribution,
            onDeleteContribution = viewModel::deleteContribution,
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** Stateless goal detail content. */
@Composable
fun GoalDetailContent(
    state: GoalDetailUiState,
    onBack: () -> Unit,
    onUpdateContribution: (GoalContribution) -> Unit,
    onDeleteContribution: (GoalContribution) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
    var editingId by rememberSaveable { mutableLongStateOf(-1L) }
    var deleteId by rememberSaveable { mutableLongStateOf(-1L) }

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
                    }
                }
            }
            item(key = "contributions_header") {
                Text(
                    text = stringResource(R.string.goal_detail_contributions),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                )
            }
            if (state.contributions.isEmpty()) {
                item(key = "contributions_empty") {
                    Text(
                        text = stringResource(R.string.goal_detail_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            } else {
                items(
                    items = state.contributions,
                    key = { contribution -> contribution.id },
                ) { contribution ->
                    ContributionRow(
                        contribution = contribution,
                        dateLabel = contribution.date.format(dateFormatter),
                        onEdit = {
                            SoundEffects.play(SoundEffect.CLICK)
                            editingId = contribution.id
                        },
                        onDelete = {
                            SoundEffects.play(SoundEffect.CLICK)
                            deleteId = contribution.id
                        },
                    )
                }
            }
        }
    }

    val editing = state.contributions.firstOrNull { it.id == editingId }
    if (editing != null) {
        ContributionDialog(
            title = stringResource(R.string.goal_contribution_edit_title),
            showIncomeOption = false,
            incomeCategories = emptyList(),
            initialAmountMinor = editing.amountMinor,
            initialDate = editing.date,
            initialNote = editing.note,
            onSave = { amountMinor, date, note, _, _ ->
                onUpdateContribution(
                    editing.copy(
                        amountMinor = amountMinor,
                        date = date,
                        note = note,
                    ),
                )
                editingId = -1L
            },
            onDismiss = { editingId = -1L },
        )
    }

    val deleting = state.contributions.firstOrNull { it.id == deleteId }
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deleteId = -1L },
            title = { Text(text = stringResource(R.string.goal_contribution_delete_title)) },
            text = { Text(text = stringResource(R.string.goal_contribution_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        SoundEffects.play(SoundEffect.CLICK)
                        onDeleteContribution(deleting)
                        deleteId = -1L
                    },
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        SoundEffects.play(SoundEffect.CLICK)
                        deleteId = -1L
                    },
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun ContributionRow(
    contribution: GoalContribution,
    dateLabel: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatAmount(contribution.amountMinor),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            if (contribution.note.isNotBlank()) {
                Text(
                    text = contribution.note,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = stringResource(R.string.goal_detail_edit_contribution),
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.goal_detail_delete_contribution),
            )
        }
    }
}

private val PreviewGoalState = GoalDetailUiState(
    goal = GainGoal(
        id = 1,
        name = "Laptop",
        targetMinor = 500_00L,
        createdAtMillis = 1,
        isArchived = false,
    ),
    savedMinor = 320_00L,
    contributions = listOf(
        GoalContribution(2, 1, 120_00L, LocalDate.of(2026, 12, 29), "December side gig"),
        GoalContribution(1, 1, 200_00L, LocalDate.of(2026, 12, 10), ""),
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
                onUpdateContribution = {},
                onDeleteContribution = {},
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
                state = PreviewGoalState.copy(savedMinor = 0L, contributions = emptyList()),
                onBack = {},
                onUpdateContribution = {},
                onDeleteContribution = {},
            )
        }
    }
}
