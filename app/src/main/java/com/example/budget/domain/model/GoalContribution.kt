package com.example.budget.domain.model

import java.time.LocalDate

/** An amount added toward a [GainGoal]. */
data class GoalContribution(
    val id: Long,
    val goalId: Long,
    val amountMinor: Long,
    val date: LocalDate,
    val note: String,
)
