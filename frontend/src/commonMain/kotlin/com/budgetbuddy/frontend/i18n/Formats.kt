package com.budgetbuddy.frontend.i18n

import kotlin.math.absoluteValue

import androidx.compose.runtime.staticCompositionLocalOf

/** Amounts, dates and months as the user prefers. The only place that formats them. */
class Formats(
    private val language: Language = Language.SPANISH,
    private val datePattern: String = "dd/MM/yyyy",
    private val currency: String = "EUR",
) {
    /** `-1.234,50 €` in Spanish, `-€1,234.50` in English. [signed] also shows `+`. */
    fun money(
        amountMinor: Long,
        signed: Boolean = false,
    ): String {
        val sign =
            when {
                amountMinor < 0 -> "−"
                signed && amountMinor > 0 -> "+"
                else -> ""
            }
        val number = number(amountMinor)
        val symbol = SYMBOLS[currency] ?: currency
        return if (language == Language.SPANISH) "$sign$number $symbol" else "$sign$symbol$number"
    }

    /** The absolute amount without currency, as `1.234,50`. */
    fun number(amountMinor: Long): String {
        val absolute = amountMinor.absoluteValue
        val units =
            (absolute / 100)
                .toString()
                .reversed()
                .chunked(3)
                .joinToString(if (language == Language.SPANISH) "." else ",")
                .reversed()
        val cents = (absolute % 100).toString().padStart(2, '0')
        return units + (if (language == Language.SPANISH) "," else ".") + cents
    }

    /** [isoDate] (`2026-12-23`) in the pattern of the user. */
    fun date(isoDate: String): String {
        val (year, month, day) = isoDate.split('-')
        return datePattern.replace("yyyy", year).replace("MM", month).replace("dd", day)
    }

    /** `Diciembre 2026` for `2026-12`. */
    fun month(isoMonth: String): String {
        val (year, month) = isoMonth.split('-')
        return "${language.texts.monthNames[month.toInt() - 1]} $year"
    }

    private companion object {
        val SYMBOLS = mapOf("EUR" to "€", "USD" to "$", "GBP" to "£", "CHF" to "CHF ")
    }
}

val LocalFormats = staticCompositionLocalOf { Formats() }
