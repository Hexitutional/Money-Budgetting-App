package com.example.budget.domain.usecase

import com.example.budget.domain.model.CategoryTotal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartAggregationTest {
    private fun total(id: Long, name: String, amountMinor: Long) = CategoryTotal(
        categoryId = id,
        categoryName = name,
        iconKey = "food",
        colorArgb = 0xFFFF6F61.toInt(),
        totalMinor = amountMinor,
    )

    @Test
    fun emptyTotalsOrZeroTotal_returnsEmptyLists() {
        assertTrue(buildChartSlices(emptyList(), totalMinor = 100).isEmpty())
        assertTrue(buildChartSlices(listOf(total(1, "Food", 100)), totalMinor = 0).isEmpty())
        assertTrue(buildRankedSlices(emptyList(), totalMinor = 100).isEmpty())
        assertTrue(buildRankedSlices(listOf(total(1, "Food", 100)), totalMinor = 0).isEmpty())
    }

    @Test
    fun singleCategory_isOneSliceAt100Percent() {
        val slices = buildChartSlices(listOf(total(1, "Food", 1500)), totalMinor = 1500)

        assertEquals(1, slices.size)
        assertEquals(100.0, slices.single().percent, 0.0001)
        assertFalse(slices.single().isOther)
    }

    @Test
    fun fourOrFewerCategories_haveNoOtherBucketAndAreLargestFirst() {
        val totals = listOf(
            total(1, "A", 100),
            total(2, "B", 400),
            total(3, "C", 200),
            total(4, "D", 300),
        )

        val slices = buildChartSlices(totals, totalMinor = 1000)

        assertEquals(listOf("B", "D", "C", "A"), slices.map { it.categoryName })
        assertTrue(slices.none { it.isOther })
    }

    @Test
    fun moreThanFourCategories_groupsTheRestIntoOther() {
        val totals = listOf(
            total(1, "A", 500),
            total(2, "B", 400),
            total(3, "C", 300),
            total(4, "D", 200),
            total(5, "E", 70),
            total(6, "F", 30),
        )

        val slices = buildChartSlices(totals, totalMinor = 1500)

        assertEquals(listOf("A", "B", "C", "D"), slices.take(4).map { it.categoryName })
        val other = slices.last()
        assertTrue(other.isOther)
        assertNull(other.categoryId)
        assertEquals(100L, other.amountMinor)
        assertEquals(CHART_OTHER_COLOR_ARGB, other.colorArgb)
    }

    @Test
    fun shares_addUpTo100Percent() {
        val totals = listOf(total(1, "A", 333), total(2, "B", 333), total(3, "C", 334))
        val slices = buildChartSlices(totals, totalMinor = 1000)
        assertEquals(100.0, slices.sumOf { it.percent }, 1e-6)

        val many = (1L..7L).map { total(it, "C$it", it * 37L) }
        val manyTotal = many.sumOf { it.totalMinor }
        val manySlices = buildChartSlices(many, manyTotal)
        assertEquals(5, manySlices.size)
        assertEquals(100.0, manySlices.sumOf { it.percent }, 1e-6)
    }

    @Test
    fun rankedList_containsEveryCategoryWithItsShare() {
        val totals = listOf(
            total(1, "A", 100),
            total(2, "B", 300),
            total(3, "C", 200),
            total(4, "D", 50),
            total(5, "E", 50),
        )

        val ranked = buildRankedSlices(totals, totalMinor = 700)

        assertEquals(5, ranked.size)
        assertEquals("B", ranked.first().categoryName)
        assertEquals(300L, ranked.first().amountMinor)
        assertEquals(100.0, ranked.sumOf { it.percent }, 1e-6)
        assertTrue(ranked.none { it.isOther })
    }
}
