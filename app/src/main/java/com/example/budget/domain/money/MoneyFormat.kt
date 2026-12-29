package com.example.budget.domain.money

/**
 * Formats a signed amount in minor units for display.
 *
 * Whole amounts show no decimals ("-15", "150"); everything else shows 2 decimals ("-4.20").
 * Expenses are passed as negative values so they get a leading minus.
 */
fun formatAmount(minor: Long): String {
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
