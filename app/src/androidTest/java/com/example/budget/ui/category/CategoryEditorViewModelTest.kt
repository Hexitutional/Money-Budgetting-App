package com.example.budget.ui.category

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.repository.CategoryRepository
import com.example.budget.domain.model.TransactionType
import com.example.budget.ui.components.CategoryColors
import com.example.budget.ui.navigation.BudgetRoutes
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CategoryEditorViewModelTest {
    private lateinit var database: BudgetDatabase
    private lateinit var categoryRepository: CategoryRepository
    private val viewModels = mutableListOf<CategoryEditorViewModel>()

    @Before
    fun setUp() {
        database = createTestDatabase()
        categoryRepository = CategoryRepository(database.categoryDao())
    }

    @After
    fun tearDown() {
        viewModels.forEach { it.viewModelScope.cancel() }
        database.close()
    }

    private fun createViewModel(
        type: TransactionType,
        categoryId: Long? = null,
    ): CategoryEditorViewModel {
        val args = buildMap<String, Any?> {
            put(BudgetRoutes.CATEGORY_ARG_TYPE, type.name)
            if (categoryId != null) put(BudgetRoutes.CATEGORY_ARG_ID, categoryId)
        }
        return CategoryEditorViewModel(
            savedStateHandle = SavedStateHandle(args),
            categoryRepository = categoryRepository,
        ).also { viewModels += it }
    }

    @Test
    fun newCategory_savesTrimmedNameWithChosenColorAndIcon() = runBlocking {
        val viewModel = createViewModel(TransactionType.EXPENSE)
        viewModel.onNameChanged("  Coffee  ")
        viewModel.onColorSelected(CategoryColors[5])
        viewModel.onIconSelected("coffee")
        assertTrue(viewModel.uiState.value.canSave)

        viewModel.onSave()
        withTimeout(5_000) { viewModel.uiState.first { it.isDone } }

        val created = categoryRepository.getActiveCategories(TransactionType.EXPENSE).last()
        assertEquals("Coffee", created.name)
        assertEquals("coffee", created.iconKey)
        assertEquals(CategoryColors[5], created.colorArgb)
        assertFalse(created.isPreset)
        assertEquals(TransactionType.EXPENSE, created.type)
    }

    @Test
    fun blankName_disablesSaveAndCreatesNothing() = runBlocking {
        val viewModel = createViewModel(TransactionType.INCOME)
        viewModel.onNameChanged("   ")

        assertFalse(viewModel.uiState.value.canSave)
        viewModel.onSave()

        assertEquals(4, categoryRepository.getActiveCategories(TransactionType.INCOME).size)
        assertFalse(viewModel.uiState.value.isDone)
    }

    @Test
    fun editExistingCategory_loadsFieldsAndSavesChanges() = runBlocking {
        val food = database.categoryDao().getActiveByType(TransactionType.EXPENSE)
            .first { it.name == "Food" }
        val viewModel = createViewModel(TransactionType.EXPENSE, food.id)
        withTimeout(5_000) { viewModel.uiState.first { it.isEditing && it.name == "Food" } }

        viewModel.onNameChanged("Dining")
        viewModel.onIconSelected("coffee")
        viewModel.onColorSelected(CategoryColors[2])
        viewModel.onSave()
        withTimeout(5_000) { viewModel.uiState.first { it.isDone } }

        val updated = categoryRepository.getCategory(food.id)!!
        assertEquals("Dining", updated.name)
        assertEquals("coffee", updated.iconKey)
        assertEquals(CategoryColors[2], updated.colorArgb)
        assertTrue(updated.isPreset)
    }

    @Test
    fun archive_hidesCategoryAndListsItAsArchived() = runBlocking {
        val food = database.categoryDao().getActiveByType(TransactionType.EXPENSE)
            .first { it.name == "Food" }
        val viewModel = createViewModel(TransactionType.EXPENSE, food.id)
        withTimeout(5_000) { viewModel.uiState.first { it.name == "Food" } }

        viewModel.onArchiveConfirmed()
        withTimeout(5_000) { viewModel.uiState.first { it.isDone } }

        val stored = database.categoryDao().getById(food.id)
        assertNotNull(stored)
        assertTrue(stored!!.isArchived)
        assertEquals(
            13,
            categoryRepository.getActiveCategories(TransactionType.EXPENSE).size,
        )
        val archived = withTimeout(5_000) {
            viewModel.uiState.first { state -> state.archivedCategories.any { it.id == food.id } }
        }
        assertTrue(archived.archivedCategories.any { it.id == food.id })
    }

    @Test
    fun restore_returnsArchivedCategoryToActiveList() = runBlocking {
        val food = database.categoryDao().getActiveByType(TransactionType.EXPENSE)
            .first { it.name == "Food" }
        database.categoryDao().archive(food.id)
        val viewModel = createViewModel(TransactionType.EXPENSE)
        withTimeout(5_000) {
            viewModel.uiState.first { state -> state.archivedCategories.any { it.id == food.id } }
        }

        viewModel.onRestore(food.id)
        withTimeout(5_000) {
            viewModel.uiState.first { state -> state.archivedCategories.none { it.id == food.id } }
        }

        assertFalse(categoryRepository.getCategory(food.id)!!.isArchived)
        assertEquals(
            14,
            categoryRepository.getActiveCategories(TransactionType.EXPENSE).size,
        )
    }
}
