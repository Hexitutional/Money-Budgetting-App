package com.example.budget.domain.model

/** Total spent or earned in a category, with display metadata for chart legends. */
data class CategoryTotal(
    val categoryId: Long,
    val categoryName: String,
    val iconKey: String,
    val colorArgb: Int,
    val totalMinor: Long,
)
