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

    /** What the user typed as a date, as `2026-12-23`; null if it is not one. */
    fun readDate(typed: String): String? {
        val parts = typed.trim().split('/', '-', '.')
        val order = datePattern.split('/', '-')
        if (parts.size != order.size || parts.any { it.isEmpty() || !it.all(Char::isDigit) }) return null
        val byField = order.zip(parts).toMap()
        if (byField.getValue("yyyy").length != 4 || parts.any { it.length > 4 }) return null
        return isoDate(
            byField.getValue("yyyy").toInt(),
            byField.getValue("MM").toInt(),
            byField.getValue("dd").toInt(),
        )
    }

    /**
     * What the user typed as an amount, in cents; null if it is not one. Both `1.234,5` and `1,234.5` are
     * accepted: a last separator with one or two digits after it starts the decimals.
     */
    fun readAmount(typed: String): Long? {
        val text = typed.filterNot { it.isWhitespace() || it in "€$£" }.replace('−', '-')
        val match = AMOUNT.matchEntire(text) ?: return null
        val (sign, units, _, decimals) = match.destructured
        val cents = (units.filter(Char::isDigit) + decimals.padEnd(2, '0')).toLongOrNull() ?: return null
        return if (sign == "-") -cents else cents
    }

    /** `Diciembre 2026` for `2026-12`. */
    fun month(isoMonth: String): String {
        val (year, month) = isoMonth.split('-')
        return "${language.texts.monthNames[month.toInt() - 1]} $year"
    }

    /** `23 de diciembre` for `2026-12-23`, with the year if it is not that of [today]; and today by its name. */
    fun day(
        isoDate: String,
        today: String,
    ): String {
        if (isoDate == today) return language.texts.today
        val (year, month, day) = isoDate.split('-')
        val name = language.texts.monthNames[month.toInt() - 1]
        return if (year == today.take(4)) {
            language.texts.dayOf(day.toInt(), name)
        } else {
            language.texts.dayOfYear(day.toInt(), name, year)
        }
    }

    /** `dic` for `2026-12`. */
    fun monthName(isoMonth: String): String = shortMonth(isoMonth).substringBefore(' ')

    /** `dic 26` for `2026-12`, for the axis of a chart. */
    fun shortMonth(isoMonth: String): String {
        val (year, month) = isoMonth.split('-')
        return "${language.texts.inSentence(language.texts.monthNames[month.toInt() - 1].take(3))} ${year.takeLast(2)}"
    }

    /** Without cents, for a figure that is only an estimate: `12.300 €`. */
    fun roughMoney(amountMinor: Long): String {
        val units = (amountMinor.absoluteValue + 50) / 100 * 100
        val decimals = if (language == Language.SPANISH) ",00" else ".00"
        return money(if (amountMinor < 0) -units else units).replace(decimals, "")
    }

    private companion object {
        val AMOUNT = Regex("""(-?)(\d+|\d{1,3}(?:[.,]\d{3})+)(?:([.,])(\d{1,2}))?""")
        val SYMBOLS = mapOf("EUR" to "€", "USD" to "$", "GBP" to "£", "CHF" to "CHF ")
    }
}

val LocalFormats = staticCompositionLocalOf { Formats() }
