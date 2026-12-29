package com.example.budget.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.entity.CategoryEntity
import com.example.budget.domain.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertTrue(dao.observeArchivedByType(TransactionType.EXPENSE).first().any { it.id == food.id })
    }

    @Test
    fun insert_addsCustomCategoryAfterExistingOnes() = runBlocking {
        val dao = database.categoryDao()
        assertEquals(13, dao.maxSortOrder(TransactionType.EXPENSE))

        val id = dao.insert(
            CategoryEntity(
                name = "Coffee",
                type = TransactionType.EXPENSE,
                iconKey = "coffee",
                colorArgb = 0xFFFFA726.toInt(),
                isPreset = false,
                sortOrder = dao.maxSortOrder(TransactionType.EXPENSE) + 1,
            ),
        )

        val active = dao.getActiveByType(TransactionType.EXPENSE)
        assertEquals(15, active.size)
        val created = active.last()
        assertEquals(id, created.id)
        assertEquals("Coffee", created.name)
        assertFalse(created.isPreset)
        assertEquals(14, created.sortOrder)
    }

    @Test
    fun maxSortOrder_returnsHighestOrderForTypeOrDefault() = runBlocking {
        val dao = database.categoryDao()
        assertEquals(3, dao.maxSortOrder(TransactionType.INCOME))
    }

    @Test
    fun update_changesOnlyEditableFields() = runBlocking {
        val dao = database.categoryDao()
        val food = dao.getActiveByType(TransactionType.EXPENSE).first()

        dao.update(id = food.id, name = "Dining", iconKey = "coffee", colorArgb = 0xFF00BFA5.toInt())

        val updated = dao.getById(food.id)!!
        assertEquals("Dining", updated.name)
        assertEquals("coffee", updated.iconKey)
        assertEquals(0xFF00BFA5.toInt(), updated.colorArgb)
        assertEquals(food.type, updated.type)
        assertEquals(food.isPreset, updated.isPreset)
        assertEquals(food.sortOrder, updated.sortOrder)
    }

    @Test
    fun unarchive_restoresCategoryToActiveList() = runBlocking {
        val dao = database.categoryDao()
        val food = dao.getActiveByType(TransactionType.EXPENSE).first()
        dao.archive(food.id)

        dao.unarchive(food.id)

        assertFalse(dao.getById(food.id)!!.isArchived)
        assertTrue(dao.getActiveByType(TransactionType.EXPENSE).any { it.id == food.id })
        assertTrue(dao.observeArchivedByType(TransactionType.EXPENSE).first().none { it.id == food.id })
    }
}
