package com.example.budget.domain.model

import java.time.LocalDate

/**
 * A single income or expense entry.
 *
 * [amountMinor] is a positive amount in minor units; the sign comes from [type].
 */
data class Transaction(
    val id: Long,
    val type: TransactionType,
    val amountMinor: Long,
    val categoryId: Long,
    val note: String,
    val date: LocalDate,
    val createdAtMillis: Long,
)
