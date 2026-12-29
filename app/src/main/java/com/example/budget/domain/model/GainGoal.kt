package com.example.budget.domain.model

/** A savings target topped up by goal contributions. */
data class GainGoal(
    val id: Long,
    val name: String,
    val targetMinor: Long,
    val createdAtMillis: Long,
    val isArchived: Boolean,
)
