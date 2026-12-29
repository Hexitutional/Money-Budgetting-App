package com.example.budget.domain.usecase

import com.example.budget.domain.model.CategoryTotal
import com.example.budget.domain.model.ChartSlice

/** Number of individual categories shown before the remaining ones are grouped into "Other". */
const val CHART_TOP_CATEGORY_COUNT = 4

/** Colour of the aggregated "Other" bucket in the donut chart. */
const val CHART_OTHER_COLOR_ARGB = 0xFF9E9E9E.toInt()

/**
 * Builds the donut/legend slices: the top [CHART_TOP_CATEGORY_COUNT] categories by amount,
 * followed by an "Other" bucket summing the rest when there are more than four categories.
 * Slices are ordered largest first and percentages are shares of [totalMinor].
 */
fun buildChartSlices(totals: List<CategoryTotal>, totalMinor: Long): List<ChartSlice> {
    if (totals.isEmpty() || totalMinor <= 0L) return emptyList()
    val sorted = totals.sortedByDescending { it.totalMinor }
    val slices = sorted
        .take(CHART_TOP_CATEGORY_COUNT)
        .map { it.toSlice(totalMinor) }
        .toMutableList()
    val rest = sorted.drop(CHART_TOP_CATEGORY_COUNT)
    if (rest.isNotEmpty()) {
        val restAmount = rest.sumOf { it.totalMinor }
        slices += ChartSlice(
            categoryId = null,
            categoryName = "",
            iconKey = "other",
            colorArgb = CHART_OTHER_COLOR_ARGB,
            amountMinor = restAmount,
            percent = percentOf(restAmount, totalMinor),
            isOther = true,
        )
    }
    return slices
}

/** Builds the ranked list: one slice per category, largest first, as shares of [totalMinor]. */
fun buildRankedSlices(totals: List<CategoryTotal>, totalMinor: Long): List<ChartSlice> {
    if (totals.isEmpty() || totalMinor <= 0L) return emptyList()
    return totals.sortedByDescending { it.totalMinor }.map { it.toSlice(totalMinor) }
}

private fun CategoryTotal.toSlice(periodTotalMinor: Long) = ChartSlice(
    categoryId = categoryId,
    categoryName = categoryName,
    iconKey = iconKey,
    colorArgb = colorArgb,
    amountMinor = totalMinor,
    percent = percentOf(totalMinor, periodTotalMinor),
)

private fun percentOf(amountMinor: Long, totalMinor: Long): Double =
    amountMinor * 100.0 / totalMinor
