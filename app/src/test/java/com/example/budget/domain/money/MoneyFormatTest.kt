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
        assertEquals("1,234.56", formatAmount(123456))
        assertEquals("0.05", formatAmount(5))
    }

    @Test
    fun negativeAmounts_getLeadingMinus() {
        assertEquals("-15", formatAmount(-1500))
        assertEquals("-4.20", formatAmount(-420))
        assertEquals("-0.05", formatAmount(-5))
        assertEquals("-1,234.56", formatAmount(-123456))
    }

    @Test
    fun thousands_areGroupedWithCommas() {
        assertEquals("999", formatAmount(99900))
        assertEquals("1,000", formatAmount(100000))
        assertEquals("12,345", formatAmount(1234500))
        assertEquals("1,000,000", formatAmount(100000000))
        assertEquals("1,000.05", formatAmount(100005))
    }

    @Test
    fun formatAmountPlain_omitsCommas() {
        assertEquals("1000", formatAmountPlain(100000))
        assertEquals("-1234.50", formatAmountPlain(-123450))
        assertEquals("0", formatAmountPlain(0))
    }

    @Test
    fun formatExpression_groupsIntegerDigitsOfEachNumber() {
        assertEquals("1,000", formatExpression("1000"))
        assertEquals("12,345+6,789", formatExpression("12345+6789"))
        assertEquals("1,234.5-5", formatExpression("1234.5-5"))
        assertEquals("999,999,999", formatExpression("999999999"))
    }

    @Test
    fun formatExpression_keepsDecimalsLeadingDotsAndIncompleteTokens() {
        assertEquals("", formatExpression(""))
        assertEquals(".5", formatExpression(".5"))
        assertEquals("0.", formatExpression("0."))
        assertEquals("1,000.", formatExpression("1000."))
        assertEquals("1,000.50", formatExpression("1000.50"))
        assertEquals("1,000+", formatExpression("1000+"))
    }
}
