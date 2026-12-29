package com.example.budget.data.local.seed

import com.example.budget.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetCategoriesTest {
    @Test
    fun expensePresets_matchSpecNamesInOrder() {
        assertEquals(
            listOf(
                "Food",
                "Gas",
                "Transport",
                "Shopping",
                "Phone",
                "Bills",
                "Entertainment",
                "Education",
                "Health",
                "Beauty",
                "Sports",
                "Social",
                "Tools",
                "Other",
            ),
            PresetCategories.expense.map { it.name },
        )
        assertTrue(PresetCategories.expense.all { it.type == TransactionType.EXPENSE })
    }

    @Test
    fun incomePresets_matchSpecNamesInOrder() {
        assertEquals(
            listOf("Part-time", "Allowance", "Salary", "Other"),
            PresetCategories.income.map { it.name },
        )
        assertTrue(PresetCategories.income.all { it.type == TransactionType.INCOME })
    }

    @Test
    fun colorsAreDistinctWithinEachType() {
        assertEquals(
            PresetCategories.expense.size,
            PresetCategories.expense.map { it.colorArgb }.distinct().size,
        )
        assertEquals(
            PresetCategories.income.size,
            PresetCategories.income.map { it.colorArgb }.distinct().size,
        )
    }

    @Test
    fun iconKeysAreUniqueWithinEachType() {
        assertEquals(
            PresetCategories.expense.size,
            PresetCategories.expense.map { it.iconKey }.distinct().size,
        )
        assertEquals(
            PresetCategories.income.size,
            PresetCategories.income.map { it.iconKey }.distinct().size,
        )
    }

    @Test
    fun sortOrdersAreSequentialWithinEachType() {
        assertEquals(
            PresetCategories.expense.indices.toList(),
            PresetCategories.expense.map { it.sortOrder },
        )
        assertEquals(
            PresetCategories.income.indices.toList(),
            PresetCategories.income.map { it.sortOrder },
        )
    }
}
