package com.example.budget.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test

class CalculatorInputTest {
    @Test
    fun leadingDot_isAccepted() {
        val expression = CalculatorInput.appendDigit(CalculatorInput.appendDecimal(""), '5')
        assertEquals(".5", expression)
    }

    @Test
    fun secondDecimalPointInNumber_isIgnored() {
        assertEquals("12.5", CalculatorInput.appendDecimal("12.5"))
    }

    @Test
    fun thirdDecimalDigit_isIgnored() {
        assertEquals("1.23", CalculatorInput.appendDigit("1.23", '4'))
    }

    @Test
    fun moreThanNineIntegerDigits_isIgnored() {
        var expression = ""
        "1234567890".forEach { digit ->
            expression = CalculatorInput.appendDigit(expression, digit)
        }
        assertEquals("123456789", expression)
    }

    @Test
    fun operatorAtStart_isIgnored() {
        assertEquals("", CalculatorInput.appendOperator("", '+'))
        assertEquals("", CalculatorInput.appendOperator("", '-'))
    }

    @Test
    fun repeatedOperator_replacesPreviousOperator() {
        val plus = CalculatorInput.appendOperator("12", '+')
        assertEquals("12+", plus)
        assertEquals("12-", CalculatorInput.appendOperator(plus, '-'))
        assertEquals("12+", CalculatorInput.appendOperator("12-", '+'))
    }

    @Test
    fun leadingZero_isReplacedByTypedDigit() {
        assertEquals("5", CalculatorInput.appendDigit("0", '5'))
        assertEquals("12+5", CalculatorInput.appendDigit("12+0", '5'))
    }

    @Test
    fun backspace_removesLastCharacter() {
        assertEquals("12.5", CalculatorInput.backspace("12.5+"))
        assertEquals("", CalculatorInput.backspace("7"))
    }

    @Test
    fun clear_returnsEmptyExpression() {
        assertEquals("", CalculatorInput.clear())
    }
}
