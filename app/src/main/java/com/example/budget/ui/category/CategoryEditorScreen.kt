package com.example.budget.ui.category

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.budget.R
import com.example.budget.domain.model.Category
import com.example.budget.domain.model.TransactionType
import com.example.budget.ui.components.CategoryColors
import com.example.budget.ui.components.CategoryIconChoices
import com.example.budget.ui.components.GradientButton
import com.example.budget.ui.components.SoundEffect
import com.example.budget.ui.components.SoundEffects
import com.example.budget.ui.components.categoryIcon
import com.example.budget.ui.theme.BudgetTheme
import com.example.budget.ui.theme.categoryGradientBrush

private const val PALETTE_COLUMNS = 6
private const val ICON_COLUMNS = 5

/** Full-screen route for creating or editing a category. */
@Composable
fun CategoryEditorScreen(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CategoryEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.isDone) {
        if (state.isDone) onDone()
    }

    CategoryEditorContent(
        state = state,
        onCancel = onDone,
        onNameChanged = viewModel::onNameChanged,
        onColorSelected = viewModel::onColorSelected,
        onIconSelected = viewModel::onIconSelected,
        onSave = viewModel::onSave,
        onArchiveConfirmed = viewModel::onArchiveConfirmed,
        onRestore = viewModel::onRestore,
        modifier = modifier,
    )
}

/** Stateless category editor content. */
@Composable
fun CategoryEditorContent(
    state: CategoryEditorUiState,
    onCancel: () -> Unit,
    onNameChanged: (String) -> Unit,
    onColorSelected: (Int) -> Unit,
    onIconSelected: (String) -> Unit,
    onSave: () -> Unit,
    onArchiveConfirmed: () -> Unit,
    onRestore: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showArchiveDialog by rememberSaveable { mutableStateOf(false) }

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
                text = stringResource(
                    if (state.isEditing) {
                        R.string.category_editor_title_edit
                    } else {
                        R.string.category_editor_title_new
                    },
                ),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = stringResource(
                    if (state.type == TransactionType.INCOME) {
                        R.string.entry_type_income
                    } else {
                        R.string.entry_type_expense
                    },
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(modifier = Modifier.height(12.dp))
            CategoryPreview(
                name = state.name.ifBlank { stringResource(R.string.category_editor_preview_name) },
                colorArgb = state.colorArgb,
                iconKey = state.iconKey,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = stringResource(R.string.category_editor_name_label)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
            )
            Spacer(modifier = Modifier.height(20.dp))
            SectionLabel(text = stringResource(R.string.category_editor_color))
            Spacer(modifier = Modifier.height(8.dp))
            ColorPicker(
                selectedColor = state.colorArgb,
                onColorSelected = onColorSelected,
            )
            Spacer(modifier = Modifier.height(20.dp))
            SectionLabel(text = stringResource(R.string.category_editor_icon))
            Spacer(modifier = Modifier.height(8.dp))
            IconPicker(
                selectedIconKey = state.iconKey,
                onIconSelected = onIconSelected,
            )
            if (state.archivedCategories.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                SectionLabel(text = stringResource(R.string.category_editor_archived_header))
                Spacer(modifier = Modifier.height(4.dp))
                state.archivedCategories.forEach { category ->
                    ArchivedCategoryRow(
                        category = category,
                        onRestore = { onRestore(category.id) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            if (state.isEditing) {
                TextButton(
                    onClick = {
                        SoundEffects.play(SoundEffect.CLICK)
                        showArchiveDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.category_editor_archive),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            GradientButton(
                onClick = {
                    SoundEffects.play(SoundEffect.CLICK)
                    onSave()
                },
                enabled = state.canSave,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.category_editor_save))
            }
        }
    }

    if (showArchiveDialog) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text(text = stringResource(R.string.category_editor_archive_title)) },
            text = { Text(text = stringResource(R.string.category_editor_archive_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        SoundEffects.play(SoundEffect.CLICK)
                        showArchiveDialog = false
                        onArchiveConfirmed()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.category_editor_archive_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        SoundEffects.play(SoundEffect.CLICK)
                        showArchiveDialog = false
                    },
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun CategoryPreview(
    name: String,
    colorArgb: Int,
    iconKey: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(categoryGradientBrush(Color(colorArgb))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = categoryIcon(iconKey),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ColorPicker(
    selectedColor: Int,
    onColorSelected: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CategoryColors.chunked(PALETTE_COLUMNS).forEachIndexed { rowIndex, rowColors ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowColors.forEachIndexed { columnIndex, colorArgb ->
                    val selected = colorArgb == selectedColor
                    val color = Color(colorArgb)
                    val checkTint = if (color.luminance() > 0.5f) Color.Black else Color.White
                    val description = stringResource(
                        R.string.category_editor_color_description,
                        rowIndex * PALETTE_COLUMNS + columnIndex + 1,
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(color)
                            .then(
                                if (selected) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    SoundEffects.play(SoundEffect.CLICK)
                                    onColorSelected(colorArgb)
                                },
                            )
                            .semantics { contentDescription = description },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = checkTint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                repeat(PALETTE_COLUMNS - rowColors.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun IconPicker(
    selectedIconKey: String,
    onIconSelected: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CategoryIconChoices.chunked(ICON_COLUMNS).forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowKeys.forEach { iconKey ->
                    val selected = iconKey == selectedIconKey
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                            )
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    SoundEffects.play(SoundEffect.CLICK)
                                    onIconSelected(iconKey)
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = categoryIcon(iconKey),
                            contentDescription = iconKey.replace('_', ' '),
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                repeat(ICON_COLUMNS - rowKeys.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ArchivedCategoryRow(
    category: Category,
    onRestore: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(categoryGradientBrush(Color(category.colorArgb))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = categoryIcon(category.iconKey),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = category.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = {
                SoundEffects.play(SoundEffect.CLICK)
                onRestore()
            },
        ) {
            Text(text = stringResource(R.string.category_editor_restore))
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CategoryEditorNewPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            CategoryEditorContent(
                state = CategoryEditorUiState(
                    type = TransactionType.EXPENSE,
                    name = "Coffee",
                    colorArgb = CategoryColors[1],
                    iconKey = "coffee",
                ),
                onCancel = {},
                onNameChanged = {},
                onColorSelected = {},
                onIconSelected = {},
                onSave = {},
                onArchiveConfirmed = {},
                onRestore = {},
            )
        }
    }
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CategoryEditorEditPreview() {
    BudgetTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            CategoryEditorContent(
                state = CategoryEditorUiState(
                    categoryId = 7,
                    isEditing = true,
                    type = TransactionType.INCOME,
                    name = "Freelance",
                    colorArgb = CategoryColors[4],
                    iconKey = "business",
                    archivedCategories = listOf(
                        Category(
                            id = 21,
                            name = "Old job",
                            type = TransactionType.INCOME,
                            iconKey = "work",
                            colorArgb = CategoryColors[7],
                            isPreset = false,
                            sortOrder = 4,
                            isArchived = true,
                        ),
                    ),
                ),
                onCancel = {},
                onNameChanged = {},
                onColorSelected = {},
                onIconSelected = {},
                onSave = {},
                onArchiveConfirmed = {},
                onRestore = {},
            )
        }
    }
}
