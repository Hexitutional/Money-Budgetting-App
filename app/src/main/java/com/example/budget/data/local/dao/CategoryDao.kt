package com.example.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.budget.data.local.entity.CategoryEntity
import com.example.budget.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

/** Data access object for categories. */
@Dao
interface CategoryDao {
    /** Inserts a category and returns its generated id. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: CategoryEntity): Long

    /** Observes active categories of [type] ordered by [CategoryEntity.sortOrder]. */
    @Query("SELECT * FROM categories WHERE type = :type AND isArchived = 0 ORDER BY sortOrder ASC")
    fun observeActiveByType(type: TransactionType): Flow<List<CategoryEntity>>

    /** Observes archived categories of [type] ordered by [CategoryEntity.sortOrder]. */
    @Query("SELECT * FROM categories WHERE type = :type AND isArchived = 1 ORDER BY sortOrder ASC")
    fun observeArchivedByType(type: TransactionType): Flow<List<CategoryEntity>>

    /** Returns active categories of [type] ordered by [CategoryEntity.sortOrder]. */
    @Query("SELECT * FROM categories WHERE type = :type AND isArchived = 0 ORDER BY sortOrder ASC")
    suspend fun getActiveByType(type: TransactionType): List<CategoryEntity>

    /** Returns the category with [id], or null if it does not exist. */
    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    /** Returns all categories, including archived ones. */
    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC")
    suspend fun getAll(): List<CategoryEntity>

    /** Deletes all categories. */
    @Query("DELETE FROM categories")
    suspend fun clearAll()

    /** Returns the highest sort order used by any category of [type], or -1 when none exist. */
    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM categories WHERE type = :type")
    suspend fun maxSortOrder(type: TransactionType): Int

    /** Updates the editable fields of a category. */
    @Query("UPDATE categories SET name = :name, iconKey = :iconKey, colorArgb = :colorArgb WHERE id = :id")
    suspend fun update(id: Long, name: String, iconKey: String, colorArgb: Int)

    /** Archives a category instead of deleting it. */
    @Query("UPDATE categories SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: Long)

    /** Restores an archived category to the active list. */
    @Query("UPDATE categories SET isArchived = 0 WHERE id = :id")
    suspend fun unarchive(id: Long)
}
