package com.example.budget.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.budget.domain.model.TransactionType

/** Room entity for a budget category. */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorArgb: Int,
    val isPreset: Boolean,
    val sortOrder: Int,
    val isArchived: Boolean = false,
)
