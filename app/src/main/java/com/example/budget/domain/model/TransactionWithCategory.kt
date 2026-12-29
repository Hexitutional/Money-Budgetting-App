package com.example.budget.domain.model

/** A [transaction] joined with its [category] for display in lists. */
data class TransactionWithCategory(
    val transaction: Transaction,
    val category: Category,
)
