package com.example.budget.domain.money

/**
 * Formats a signed amount in minor units for display, grouping thousands with commas.
 *
 * Whole amounts show no decimals ("1,000", "-15"); everything else shows 2 decimals
 * ("-1,234.20"). Expenses are passed as negative values so they get a leading minus.
 */
fun formatAmount(minor: Long): String {
    val plain = formatAmountPlain(minor)
    return if (plain.startsWith("-")) {
        "-" + groupThousands(plain.drop(1))
    } else {
        groupThousands(plain)
    }
}

/**
 * Formats a signed amount in minor units without thousands separators.
 *
 * Used where the text must stay parseable, such as pre-filling the calculator in edit mode.
 */
fun formatAmountPlain(minor: Long): String {
    val negative = minor < 0
    val absolute = if (negative) -minor else minor
    val whole = absolute / 100
    val cents = absolute % 100
    val sign = if (negative) "-" else ""
    return if (cents == 0L) {
        "$sign$whole"
    } else {
        "$sign$whole.${cents.toString().padStart(2, '0')}"
    }
}

/**
 * Formats a calculator expression for display by grouping the integer digits of every number
 * token with commas ("1234+5.5" becomes "1,234+5.5").
 *
 * Operators, decimal points and leading dots are preserved. The raw expression should be kept
 * for evaluation.
 */
fun formatExpression(expression: String): String {
    if (expression.isEmpty()) return expression
    val result = StringBuilder()
    var index = 0
    while (index < expression.length) {
        val character = expression[index]
        if (character == '+' || character == '-') {
            result.append(character)
            index += 1
        } else {
            var end = index
            while (end < expression.length && expression[end] != '+' && expression[end] != '-') {
                end += 1
            }
            result.append(formatNumberToken(expression.substring(index, end)))
            index = end
        }
    }
    return result.toString()
}

private fun formatNumberToken(token: String): String {
    val dotIndex = token.indexOf('.')
    return if (dotIndex >= 0) {
        groupDigits(token.substring(0, dotIndex)) + token.substring(dotIndex)
    } else {
        groupDigits(token)
    }
}

private fun groupThousands(number: String): String {
    val dotIndex = number.indexOf('.')
    return if (dotIndex >= 0) {
        groupDigits(number.substring(0, dotIndex)) + number.substring(dotIndex)
    } else {
        groupDigits(number)
    }
}

private fun groupDigits(digits: String): String {
    if (digits.length <= 3) return digits
    val builder = StringBuilder()
    val firstGroupLength = digits.length % 3
    var index = 0
    if (firstGroupLength != 0) {
        builder.append(digits, 0, firstGroupLength)
        index = firstGroupLength
        if (index < digits.length) builder.append(',')
    }
    while (index < digits.length) {
        builder.append(digits, index, index + 3)
        index += 3
        if (index < digits.length) builder.append(',')
    }
    return builder.toString()
}
