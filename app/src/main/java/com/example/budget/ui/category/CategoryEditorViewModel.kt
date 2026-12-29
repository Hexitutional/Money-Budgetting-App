package com.example.budget.ui.category

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.budget.data.repository.CategoryRepository
import com.example.budget.domain.model.Category
import com.example.budget.domain.model.TransactionType
import com.example.budget.ui.components.CategoryColors
import com.example.budget.ui.components.CategoryIconChoices
import com.example.budget.ui.navigation.BudgetRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Maximum length of a category name in characters. */
const val CATEGORY_NAME_MAX_LENGTH = 24

/** UI state for the category create/edit screen. */
data class CategoryEditorUiState(
    val categoryId: Long? = null,
    val isEditing: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val name: String = "",
    val colorArgb: Int = CategoryColors.first(),
    val iconKey: String = CategoryIconChoices.first(),
    val archivedCategories: List<Category> = emptyList(),
    val isSaving: Boolean = false,
    val isDone: Boolean = false,
) {
    /** Whether Save is enabled: a non-blank name and no save in progress. */
    val canSave: Boolean
        get() = name.isNotBlank() && !isSaving
}

/** ViewModel for creating, editing, archiving and restoring categories. */
@HiltViewModel
class CategoryEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val categoryRepository: CategoryRepository,
) : ViewModel() {
    private val categoryId: Long =
        savedStateHandle.get<Long>(BudgetRoutes.CATEGORY_ARG_ID) ?: -1L

    private val initialType: TransactionType =
        savedStateHandle.get<String>(BudgetRoutes.CATEGORY_ARG_TYPE)
            ?.let { saved -> runCatching { TransactionType.valueOf(saved) }.getOrNull() }
            ?: TransactionType.EXPENSE

    private val _uiState = MutableStateFlow(
        CategoryEditorUiState(
            categoryId = categoryId.takeIf { it > 0 },
            isEditing = categoryId > 0,
            type = initialType,
        ),
    )
    val uiState: StateFlow<CategoryEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.map { it.type }
                .distinctUntilChanged()
                .collectLatest { type ->
                    categoryRepository.observeArchivedCategories(type).collect { archived ->
                        _uiState.update { it.copy(archivedCategories = archived) }
                    }
                }
        }
        if (categoryId > 0) {
            viewModelScope.launch { loadCategory(categoryId) }
        }
    }

    private suspend fun loadCategory(id: Long) {
        val category = categoryRepository.getCategory(id) ?: return
        _uiState.update { state ->
            state.copy(
                categoryId = category.id,
                isEditing = true,
                type = category.type,
                name = category.name,
                colorArgb = category.colorArgb,
                iconKey = category.iconKey,
            )
        }
    }

    /** Updates the name, capped at [CATEGORY_NAME_MAX_LENGTH] characters. */
    fun onNameChanged(name: String) {
        _uiState.update { it.copy(name = name.take(CATEGORY_NAME_MAX_LENGTH)) }
    }

    /** Selects a colour from the palette. */
    fun onColorSelected(colorArgb: Int) {
        _uiState.update { it.copy(colorArgb = colorArgb) }
    }

    /** Selects an icon key from the palette. */
    fun onIconSelected(iconKey: String) {
        _uiState.update { it.copy(iconKey = iconKey) }
    }

    /** Saves the new or edited category and finishes when the name is valid. */
    fun onSave() {
        val state = _uiState.value
        if (!state.canSave) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val existingId = state.categoryId
            if (existingId != null) {
                categoryRepository.updateCategory(
                    id = existingId,
                    name = state.name,
                    iconKey = state.iconKey,
                    colorArgb = state.colorArgb,
                )
            } else {
                categoryRepository.createCategory(
                    name = state.name,
                    type = state.type,
                    iconKey = state.iconKey,
                    colorArgb = state.colorArgb,
                )
            }
            _uiState.update { it.copy(isSaving = false, isDone = true) }
        }
    }

    /** Archives the category being edited, preserving its transactions, and finishes. */
    fun onArchiveConfirmed() {
        val id = _uiState.value.categoryId ?: return
        viewModelScope.launch {
            categoryRepository.archiveCategory(id)
            _uiState.update { it.copy(isDone = true) }
        }
    }

    /** Restores an archived category of the current type. */
    fun onRestore(categoryId: Long) {
        viewModelScope.launch { categoryRepository.unarchiveCategory(categoryId) }
    }
}
