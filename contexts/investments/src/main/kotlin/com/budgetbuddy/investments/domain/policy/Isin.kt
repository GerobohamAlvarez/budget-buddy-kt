package com.budgetbuddy.investments.domain.policy

/** Rule for the ISIN: two letters of the country, nine letters or digits and a check digit. */
object Isin {
    private val SHAPE = Regex("[A-Z]{2}[A-Z0-9]{9}[0-9]")

    /** In capitals and without spaces, or null if it is not valid. */
    fun valid(typed: String): String? =
        typed.filterNot { it.isWhitespace() }.uppercase().takeIf { SHAPE.matches(it) && hasCheckDigit(it) }

    /** Luhn over the digits, with A as 10 and Z as 35. */
    private fun hasCheckDigit(isin: String): Boolean {
        val digits = isin.map { it.digitToInt(radix = 36) }.joinToString("")
        val sum =
            digits.reversed().withIndex().sumOf { (place, digit) ->
                val value = digit.digitToInt() * if (place % 2 == 1) 2 else 1
                value / 10 + value % 10
            }
        return sum % 10 == 0
    }
}
