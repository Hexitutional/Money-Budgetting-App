package com.example.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.example.budget.data.local.entity.CategoryEntity
import com.example.budget.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

/** Data access object for categories. */
@Dao
interface CategoryDao {
    /** Observes active categories of [type] ordered by [CategoryEntity.sortOrder]. */
    @Query("SELECT * FROM categories WHERE type = :type AND isArchived = 0 ORDER BY sortOrder ASC")
    fun observeActiveByType(type: TransactionType): Flow<List<CategoryEntity>>

    /** Returns active categories of [type] ordered by [CategoryEntity.sortOrder]. */
    @Query("SELECT * FROM categories WHERE type = :type AND isArchived = 0 ORDER BY sortOrder ASC")
    suspend fun getActiveByType(type: TransactionType): List<CategoryEntity>

    /** Returns the category with [id], or null if it does not exist. */
    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    /** Returns all categories, including archived ones. */
    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC")
    suspend fun getAll(): List<CategoryEntity>

    /** Archives a category instead of deleting it. */
    @Query("UPDATE categories SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: Long)
}
