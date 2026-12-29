package com.example.budget.domain.usecase

/**
 * Applies the entry keypad rules to a calculator expression string.
 *
 * Invalid presses are ignored silently: an operator at the start, a second decimal point
 * in a number, a third decimal digit, or more than 9 integer digits. Two operators in a
 * row replace the previous operator.
 */
object CalculatorInput {
    /** Maximum number of integer digits allowed in one number. */
    const val MAX_INTEGER_DIGITS = 9

    /** Maximum number of decimal digits allowed in one number. */
    const val MAX_DECIMAL_DIGITS = 2

    /** Appends [digit] to the current number, respecting digit and decimal caps. */
    fun appendDigit(expression: String, digit: Char): String {
        require(digit.isDigit()) { "digit must be 0-9" }
        val token = currentToken(expression)
        if (token == "0") {
            return expression.dropLast(1) + digit
        }
        val dotIndex = token.indexOf('.')
        if (dotIndex >= 0) {
            val decimalDigits = token.length - dotIndex - 1
            if (decimalDigits >= MAX_DECIMAL_DIGITS) return expression
        } else {
            if (token.length >= MAX_INTEGER_DIGITS) return expression
        }
        return expression + digit
    }

    /** Appends a decimal point unless the current number already has one. */
    fun appendDecimal(expression: String): String {
        val token = currentToken(expression)
        if (token.contains('.')) return expression
        return expression + "."
    }

    /** Appends [operator] ('+' or '-'), or replaces a trailing operator. */
    fun appendOperator(expression: String, operator: Char): String {
        require(operator == '+' || operator == '-') { "operator must be + or -" }
        if (expression.isEmpty()) return expression
        val last = expression.last()
        if (last == '+' || last == '-') {
            return expression.dropLast(1) + operator
        }
        return expression + operator
    }

    /** Deletes the last character of the expression, if any. */
    fun backspace(expression: String): String = expression.dropLast(1)

    /** Clears the entire expression. */
    fun clear(): String = ""

    private fun currentToken(expression: String): String {
        val lastOperatorIndex = expression.indexOfLast { it == '+' || it == '-' }
        return if (lastOperatorIndex >= 0) expression.substring(lastOperatorIndex + 1) else expression
    }
}
