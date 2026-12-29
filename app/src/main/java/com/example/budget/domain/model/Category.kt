package com.example.budget.domain.model

/**
 * A category for classifying income or expense transactions.
 *
 * Categories with transactions are archived rather than deleted.
 */
data class Category(
    val id: Long,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorArgb: Int,
    val isPreset: Boolean,
    val sortOrder: Int,
    val isArchived: Boolean,
)
