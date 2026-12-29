package com.example.budget.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEvaluatorTest {
    @Test
    fun plainNumber_isConvertedToMinorUnits() {
        assertEquals(15000L, CalculatorEvaluator.evaluateMinor("150"))
        assertEquals(1250L, CalculatorEvaluator.evaluateMinor("12.5"))
    }

    @Test
    fun leadingDot_isParsedAsFraction() {
        assertEquals(50L, CalculatorEvaluator.evaluateMinor(".5"))
        assertEquals(25L, CalculatorEvaluator.evaluateMinor(".25"))
    }

    @Test
    fun trailingOperator_isIgnored() {
        assertEquals(1200L, CalculatorEvaluator.evaluateMinor("12+"))
        assertEquals(1200L, CalculatorEvaluator.evaluateMinor("12-"))
    }

    @Test
    fun additionAndSubtraction_areEvaluatedWithBigDecimal() {
        assertEquals(1550L, CalculatorEvaluator.evaluateMinor("12.5+3"))
        assertEquals(950L, CalculatorEvaluator.evaluateMinor("12.5-3"))
        assertEquals(250L, CalculatorEvaluator.evaluateMinor("10-5+7.5-10"))
    }

    @Test
    fun negativeResult_isReturnedAsNegativeMinors() {
        assertEquals(-300L, CalculatorEvaluator.evaluateMinor("5-8"))
        assertEquals(-50L, CalculatorEvaluator.evaluateMinor(".5-.5-.5"))
    }

    @Test
    fun moreThanTwoDecimals_roundsHalfUp() {
        assertEquals(1L, CalculatorEvaluator.evaluateMinor("0.005"))
        assertEquals(2L, CalculatorEvaluator.evaluateMinor("0.015"))
    }

    @Test
    fun repeatedOperatorsInRawExpression_areInvalid() {
        assertNull(CalculatorEvaluator.evaluateMinor("12++3"))
        assertNull(CalculatorEvaluator.evaluateMinor("+12"))
    }

    @Test
    fun emptyOrInvalidExpression_returnsNull() {
        assertNull(CalculatorEvaluator.evaluateMinor(""))
        assertNull(CalculatorEvaluator.evaluateMinor("abc"))
    }

    @Test
    fun containsOperator_detectsOperators() {
        assertTrue(CalculatorEvaluator.containsOperator("12+3"))
        assertTrue(CalculatorEvaluator.containsOperator("12-"))
        assertFalse(CalculatorEvaluator.containsOperator("12.5"))
        assertFalse(CalculatorEvaluator.containsOperator(".5"))
    }
}
