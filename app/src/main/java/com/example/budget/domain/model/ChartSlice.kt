package com.example.budget.domain.model

/**
 * One bucket of chart data: an amount in minor units and its share of the period total.
 *
 * The "Other" bucket has [isOther] set, a null [categoryId] and an empty [categoryName]; the UI
 * supplies its label. The ranked list always uses real categories only.
 */
data class ChartSlice(
    val categoryId: Long?,
    val categoryName: String,
    val iconKey: String,
    val colorArgb: Int,
    val amountMinor: Long,
    val percent: Double,
    val isOther: Boolean = false,
)
