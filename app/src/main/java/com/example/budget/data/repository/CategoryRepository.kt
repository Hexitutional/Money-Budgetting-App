package com.example.budget.data.repository

import com.example.budget.data.local.dao.CategoryDao
import com.example.budget.domain.model.Category
import com.example.budget.domain.model.TransactionType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Repository for reading and archiving categories. */
@Singleton
class CategoryRepository @Inject constructor(
    private val categoryDao: CategoryDao,
) {
    /** Observes active categories of [type] ordered by sort order. */
    fun observeActiveCategories(type: TransactionType): Flow<List<Category>> =
        categoryDao.observeActiveByType(type).map { entities -> entities.map { it.toDomain() } }

    /** Returns active categories of [type] ordered by sort order. */
    suspend fun getActiveCategories(type: TransactionType): List<Category> =
        categoryDao.getActiveByType(type).map { it.toDomain() }

    /** Returns the category with [id], or null if it does not exist. */
    suspend fun getCategory(id: Long): Category? = categoryDao.getById(id)?.toDomain()

    /** Archives the category instead of deleting it, preserving its transactions. */
    suspend fun archiveCategory(id: Long) = categoryDao.archive(id)
}
