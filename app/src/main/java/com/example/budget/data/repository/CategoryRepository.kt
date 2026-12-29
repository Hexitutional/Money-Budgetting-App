package com.example.budget.data.repository

import com.example.budget.data.local.dao.CategoryDao
import com.example.budget.domain.model.Category
import com.example.budget.domain.model.TransactionType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Repository for reading, creating, editing and archiving categories. */
@Singleton
class CategoryRepository @Inject constructor(
    private val categoryDao: CategoryDao,
) {
    /** Observes active categories of [type] ordered by sort order. */
    fun observeActiveCategories(type: TransactionType): Flow<List<Category>> =
        categoryDao.observeActiveByType(type).map { entities -> entities.map { it.toDomain() } }

    /** Observes archived categories of [type] ordered by sort order. */
    fun observeArchivedCategories(type: TransactionType): Flow<List<Category>> =
        categoryDao.observeArchivedByType(type).map { entities -> entities.map { it.toDomain() } }

    /** Returns active categories of [type] ordered by sort order. */
    suspend fun getActiveCategories(type: TransactionType): List<Category> =
        categoryDao.getActiveByType(type).map { it.toDomain() }

    /** Returns the category with [id], or null if it does not exist. */
    suspend fun getCategory(id: Long): Category? = categoryDao.getById(id)?.toDomain()

    /**
     * Creates a custom category at the end of [type]'s list and returns its generated id.
     * The name is trimmed and must not be blank.
     */
    suspend fun createCategory(
        name: String,
        type: TransactionType,
        iconKey: String,
        colorArgb: Int,
    ): Long {
        val trimmed = requireName(name)
        val sortOrder = categoryDao.maxSortOrder(type) + 1
        val entity = Category(
            id = 0,
            name = trimmed,
            type = type,
            iconKey = iconKey,
            colorArgb = colorArgb,
            isPreset = false,
            sortOrder = sortOrder,
            isArchived = false,
        ).toEntity()
        return categoryDao.insert(entity)
    }

    /** Updates the editable fields of the category with [id]. */
    suspend fun updateCategory(id: Long, name: String, iconKey: String, colorArgb: Int) {
        val trimmed = requireName(name)
        categoryDao.update(id = id, name = trimmed, iconKey = iconKey, colorArgb = colorArgb)
    }

    /** Archives the category instead of deleting it, preserving its transactions. */
    suspend fun archiveCategory(id: Long) = categoryDao.archive(id)

    /** Restores an archived category to the active list. */
    suspend fun unarchiveCategory(id: Long) = categoryDao.unarchive(id)

    private fun requireName(name: String): String {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Category name must not be blank" }
        return trimmed
    }
}
