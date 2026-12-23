package com.budgetbuddy.app.csv

import java.io.IOException
import java.io.StringReader
import java.io.UncheckedIOException
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.text.Normalizer
import java.time.DateTimeException
import java.time.LocalDate

import org.apache.commons.csv.CSVFormat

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

/** Rows of a bank statement: [header] and then [rows] with the same number of cells. */
class BankStatement private constructor(
    val header: List<String>,
    val rows: List<List<String>>,
) {
    /** Completes [chosen] with the names of the header and, if they say nothing, with what the cells hold. */
    fun columns(chosen: StatementColumns): StatementColumns {
        val taken = listOfNotNull(chosen.date, chosen.description, chosen.amount).toMutableSet()

        fun find(
            names: List<String>,
            fits: (List<String>) -> Boolean,
        ): Int? {
            val free = header.indices.filter { it !in taken }
            val byName = names.firstNotNullOfOrNull { name -> free.firstOrNull { header[it].plain().contains(name) } }
            return (byName ?: free.firstOrNull { column -> fits(rows.map { it[column] }.filter { it.isNotEmpty() }) })
                ?.also { taken += it }
        }

        fun mostly(read: (String) -> Any?): (List<String>) -> Boolean =
            { cells -> cells.isNotEmpty() && cells.count { read(it) != null } * 2 > cells.size }
        val date =
            chosen.date
                ?: find(DATE_NAMES, mostly { cell -> DateOrder.entries.firstNotNullOfOrNull { readDate(cell, it) } })
        val amount = chosen.amount ?: find(AMOUNT_NAMES, mostly(::readAmount))
        val description =
            chosen.description ?: find(DESCRIPTION_NAMES) { cells -> cells.any { it.any(Char::isLetter) } }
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
        private val DELIMITERS = listOf(';', ',', '\t')

        /** Reads the bytes of a CSV, or null if it has no table with two columns or more. */
        fun read(bytes: ByteArray): BankStatement? {
            val text = decode(bytes).removePrefix("\uFEFF")
            return DELIMITERS.mapNotNull { table(text, it) }.maxByOrNull {
                it.header.size *
                    it.rows.size.coerceAtMost(10)
            }
        }

        /** UTF-8 if it is valid, and if not the encoding most Spanish banks use. */
        private fun decode(bytes: ByteArray): String =
            try {
                Charsets.UTF_8
                    .newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString()
            } catch (_: CharacterCodingException) {
                String(bytes, Charset.forName("windows-1252"))
            }

        /** The lines with the most usual number of cells: banks write a title or a summary around the table. */
        private fun table(
            text: String,
            delimiter: Char,
        ): BankStatement? {
            val format =
                CSVFormat.DEFAULT
                    .builder()
                    .setDelimiter(delimiter)
                    .setIgnoreEmptyLines(true)
                    .setTrim(true)
                    .get()
            val lines =
                try {
                    format.parse(StringReader(text)).use { parser -> parser.map { it.toList() } }
                } catch (_: IOException) {
                    return null
                } catch (_: UncheckedIOException) {
                    return null
                }
            val width =
                lines
                    .filter { it.size > 1 }
                    .groupingBy { it.size }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key ?: return null
            val table = lines.filter { line -> line.size == width && line.any { it.isNotEmpty() } }
            // A title can have as many cells as the table, so the header is the line just before the first data.
            val firstData = table.indexOfFirst(::hasDateAndAmount).takeIf { it >= 0 } ?: 1
            val header = table.getOrNull(firstData - 1) ?: List(width) { "" }
            return BankStatement(header, table.drop(firstData))
        }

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

        private fun String.plain(): String =
            Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
    }
}
