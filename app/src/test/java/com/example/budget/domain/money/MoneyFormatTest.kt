package com.example.budget.domain.money

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatTest {
    @Test
    fun zero_printsSingleZero() {
        assertEquals("0", formatAmount(0))
    }

    @Test
    fun wholeAmounts_haveNoDecimals() {
        assertEquals("150", formatAmount(15000))
        assertEquals("1", formatAmount(100))
        assertEquals("15", formatAmount(1500))
    }

    @Test
    fun nonWholeAmounts_showTwoDecimals() {
        assertEquals("1.50", formatAmount(150))
        assertEquals("1234.56", formatAmount(123456))
        assertEquals("0.05", formatAmount(5))
    }

    @Test
    fun negativeAmounts_getLeadingMinus() {
        assertEquals("-15", formatAmount(-1500))
        assertEquals("-4.20", formatAmount(-420))
        assertEquals("-0.05", formatAmount(-5))
    }
}
