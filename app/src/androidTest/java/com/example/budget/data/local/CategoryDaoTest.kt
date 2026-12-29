package com.example.budget.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.domain.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CategoryDaoTest {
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
    fun observeActiveByType_returnsOnlyCategoriesOfThatType() = runBlocking {
        val expense = database.categoryDao().observeActiveByType(TransactionType.EXPENSE).first()
        val income = database.categoryDao().observeActiveByType(TransactionType.INCOME).first()
        assertEquals(14, expense.size)
        assertEquals(4, income.size)
        assertTrue(expense.all { it.type == TransactionType.EXPENSE })
        assertTrue(income.all { it.type == TransactionType.INCOME })
    }

    @Test
    fun archive_hidesCategoryFromActiveQueriesButKeepsItStored() = runBlocking {
        val dao = database.categoryDao()
        val food = dao.getActiveByType(TransactionType.EXPENSE).first()
        dao.archive(food.id)

        val active = dao.observeActiveByType(TransactionType.EXPENSE).first()
        assertEquals(13, active.size)
        assertTrue(active.none { it.id == food.id })

        val stored = dao.getById(food.id)
        assertNotNull(stored)
        assertTrue(stored!!.isArchived)
    }
}
