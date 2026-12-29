package com.example.budget.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Room entity for a gain goal. */
@Entity(tableName = "gain_goals")
data class GainGoalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val targetMinor: Long,
    val createdAtMillis: Long,
    val isArchived: Boolean = false,
)
