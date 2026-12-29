package com.example.budget.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.seed.PresetCategories
import com.example.budget.domain.model.TransactionType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PresetSeedTest {
    private lateinit var database: BudgetDatabase

    @Before
    fun setUp() {
        database = createTestDatabase()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun seedsAllPresetCategoriesOnDatabaseCreation() = runBlocking {
        val categories = database.categoryDao().getAll()
        assertEquals(PresetCategories.all.size, categories.size)
        assertEquals(14, categories.count { it.type == TransactionType.EXPENSE })
        assertEquals(4, categories.count { it.type == TransactionType.INCOME })
        assertTrue(categories.all { it.isPreset && !it.isArchived })
    }

    @Test
    fun seededExpenseCategories_matchPresetOrderColorsAndIcons() = runBlocking {
        val expense = database.categoryDao().getActiveByType(TransactionType.EXPENSE)
        assertEquals(PresetCategories.expense.map { it.name }, expense.map { it.name })
        assertEquals(PresetCategories.expense.map { it.colorArgb }, expense.map { it.colorArgb })
        assertEquals(PresetCategories.expense.map { it.iconKey }, expense.map { it.iconKey })
        assertEquals(PresetCategories.expense.map { it.sortOrder }, expense.map { it.sortOrder })
    }
}
