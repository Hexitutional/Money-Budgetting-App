package com.example.budget.domain.usecase

import java.math.BigDecimal
import java.math.RoundingMode

/** Evaluates typed calculator expressions containing `+` and `-` into minor currency units. */
object CalculatorEvaluator {
    /** Returns true when [expression] contains a `+` or `-` operator. */
    fun containsOperator(expression: String): Boolean =
        expression.drop(1).any { it == '+' || it == '-' }

    /**
     * Evaluates [expression] with [BigDecimal] and converts the result to minor units
     * (HALF_UP, 2 decimal places). A trailing operator is ignored.
     *
     * @return the amount in minor units, or null when [expression] is not a valid expression.
     */
    fun evaluateMinor(expression: String): Long? {
        val value = evaluateDecimal(expression) ?: return null
        val minor = value.setScale(2, RoundingMode.HALF_UP).movePointRight(2)
        return runCatching { minor.longValueExact() }.getOrNull()
    }

    private fun evaluateDecimal(expression: String): BigDecimal? {
        if (expression.isEmpty()) return null
        var result = BigDecimal.ZERO
        val term = StringBuilder()
        var add = true
        for (character in expression) {
            if (character == '+' || character == '-') {
                if (term.isEmpty()) return null
                val value = parseNumber(term.toString()) ?: return null
                result = if (add) result + value else result - value
                term.clear()
                add = character == '+'
            } else {
                term.append(character)
            }
        }
        if (term.isNotEmpty()) {
            val value = parseNumber(term.toString()) ?: return null
            result = if (add) result + value else result - value
        }
        return result
    }

    private fun parseNumber(text: String): BigDecimal? {
        val normalized = when {
            text == "." -> "0"
            text.startsWith(".") -> "0$text"
            text.endsWith(".") -> "${text}0"
            else -> text
        }
        return normalized.toBigDecimalOrNull()
    }
}
