package com.budgetbuddy.app.csv

import java.time.DateTimeException
import java.time.LocalDate

import com.budgetbuddy.app.csv.CsvTable.Companion.mostly

/** Order of the parts of the dates of a statement; the separator may be any. */
enum class DateOrder(
    val apiName: String,
) {
    DAY_FIRST("dd/MM/yyyy"),
    MONTH_FIRST("MM/dd/yyyy"),
    YEAR_FIRST("yyyy-MM-dd"),
}

/** Which column has each value. Null is not known. */
data class StatementColumns(
    val date: Int? = null,
    val description: Int? = null,
    val amount: Int? = null,
)

/** The table of a bank statement. */
class BankStatement private constructor(
    private val table: CsvTable,
) {
    val header get() = table.header
    val rows get() = table.rows

    /** Completes [chosen] with the names of the header and, if they say nothing, with what the cells hold. */
    fun columns(chosen: StatementColumns): StatementColumns {
        val taken = listOfNotNull(chosen.date, chosen.description, chosen.amount)
        val date =
            chosen.date
                ?: table.find(
                    DATE_NAMES,
                    taken,
                    mostly { cell -> DateOrder.entries.firstNotNullOfOrNull { readDate(cell, it) } },
                )
        val amount = chosen.amount ?: table.find(AMOUNT_NAMES, taken + listOfNotNull(date), mostly(::readAmount))
        val description =
            chosen.description
                ?: table.find(DESCRIPTION_NAMES, taken + listOfNotNull(date, amount)) { cells ->
                    cells.any { it.any(Char::isLetter) }
                }
        return StatementColumns(date, description, amount)
    }

    /** The order that reads the most dates of [column]; if several do, day first. */
    fun dateOrder(column: Int): DateOrder =
        DateOrder.entries.maxBy { order -> rows.count { readDate(it[column], order) != null } }

    companion object {
        private val DATE_NAMES = listOf("fecha valor", "f. valor", "fecha", "date", "f.")
        private val AMOUNT_NAMES = listOf("importe", "amount", "cantidad", "cuantia")
        private val DESCRIPTION_NAMES =
            listOf("concepto", "descripcion", "description", "movimiento", "detalle", "payee")

        /** Reads the bytes of a CSV, or null if it has no table with two columns or more. */
        fun read(bytes: ByteArray): BankStatement? = CsvTable.read(bytes, ::hasDateAndAmount)?.let(::BankStatement)

        private fun hasDateAndAmount(cells: List<String>): Boolean {
            val dates = cells.filter { cell -> DateOrder.entries.any { readDate(cell, it) != null } }
            return dates.isNotEmpty() && cells.any { it !in dates && readAmount(it) != null }
        }

        private val DATE_PARTS = Regex("""(\d{1,4})[/.\- ](\d{1,2})[/.\- ](\d{1,4})(?:[ T].*)?""")

        fun readDate(
            text: String,
            order: DateOrder,
        ): LocalDate? {
            val (first, second, third) = DATE_PARTS.matchEntire(text.trim())?.destructured ?: return null
            val (year, month, day) =
                when (order) {
                    DateOrder.DAY_FIRST -> Triple(third, second, first)
                    DateOrder.MONTH_FIRST -> Triple(third, first, second)
                    DateOrder.YEAR_FIRST -> Triple(first, second, third)
                }
            val fullYear =
                when (year.length) {
                    2 -> 2000 + year.toInt()
                    4 -> year.toInt()
                    else -> return null
                }
            return try {
                LocalDate.of(fullYear, month.toInt(), day.toInt()).takeIf { fullYear in 1900..2200 }
            } catch (_: DateTimeException) {
                null
            }
        }

        private val AMOUNT = Regex("""([+-]?)(\d[\d.,' ]*)([+-]?)""")

        /** Cents of `1.234,56`, `-1,234.56 €` or `12-`; null if it is not an amount. */
        fun readAmount(text: String): Long? {
            val clean =
                text
                    .replace('\u2212', '-')
                    .replace('\u00A0', ' ')
                    .replace(Regex("€|\\$|£|EUR|USD|GBP|CHF"), "")
                    .trim()
            val (before, number, after) = AMOUNT.matchEntire(clean)?.destructured ?: return null
            val separator = number.lastIndexOfAny(charArrayOf('.', ','))
            val decimals = if (separator < 0) "" else number.substring(separator + 1)
            // "1.234" is one thousand and something: three digits after the only kind of separator are not cents.
            val hasDecimals = separator >= 0 && decimals.length in 1..2 && decimals.all(Char::isDigit)
            val whole = (if (hasDecimals) number.substring(0, separator) else number).filter(Char::isDigit)
            if (whole.length > 13) return null
            val cents = whole.ifEmpty { "0" }.toLong() * 100 + if (hasDecimals) decimals.padEnd(2, '0').toLong() else 0
            return if (before == "-" || after == "-") -cents else cents
        }
    }
}
