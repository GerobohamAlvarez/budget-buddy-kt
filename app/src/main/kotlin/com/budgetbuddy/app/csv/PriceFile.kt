package com.budgetbuddy.app.csv

import java.math.BigDecimal
import java.time.DateTimeException
import java.time.LocalDate

import com.budgetbuddy.app.csv.CsvTable.Companion.mostly
import com.budgetbuddy.app.csv.CsvTable.Companion.plain
import com.budgetbuddy.investments.domain.policy.Isin

/** Which column has each value. Null is not known; [isin] is optional. */
data class PriceColumns(
    val date: Int?,
    val price: Int?,
    val isin: Int?,
)

/** A row of the file. Null is what is not there or cannot be read. */
data class PriceLine(
    val isin: String?,
    val date: LocalDate?,
    val price: BigDecimal?,
) {
    val isReadable get() = date != null && price != null
}

/** The prices of one or more funds, as the web of the fund or of the broker gives them. */
class PriceFile private constructor(
    private val table: CsvTable,
) {
    val header get() = table.header
    val rows get() = table.rows

    /** Completes the columns that the user did not choose. */
    fun columns(
        date: Int?,
        price: Int?,
    ): PriceColumns {
        val chosen = listOfNotNull(date, price)
        val dates = date ?: table.find(DATE_NAMES, chosen, mostly { cell -> readAnyDate(cell) })
        val isins = table.find(listOf("isin"), chosen + listOfNotNull(dates), mostly(Isin::valid))
        val prices = price ?: table.find(PRICE_NAMES, listOfNotNull(dates, isins), mostly(::readPrice))
        return PriceColumns(dates, prices, isins)
    }

    fun lines(columns: PriceColumns): List<PriceLine> {
        val dates = columns.date ?: return emptyList()
        val prices = columns.price ?: return emptyList()
        val order = DateOrder.entries.maxBy { order -> rows.count { readDate(it[dates], order) != null } }
        return rows.map { row ->
            val isin = columns.isin?.let { row[it].ifEmpty { null } }
            PriceLine(isin?.let { Isin.valid(it) ?: it }, readDate(row[dates], order), readPrice(row[prices]))
        }
    }

    companion object {
        private val DATE_NAMES = listOf("as of", "fecha", "date", "dia")
        private val PRICE_NAMES = listOf("nav", "liquidativo", "price", "precio", "valor", "value", "cierre", "close")

        /** Null if it has no table with two columns or more. */
        fun read(bytes: ByteArray): PriceFile? =
            CsvTable
                .read(bytes) { cells ->
                    val dates = cells.filter { readAnyDate(it) != null }
                    dates.isNotEmpty() && cells.any { it !in dates && readPrice(it) != null }
                }?.let(::PriceFile)

        private fun readAnyDate(text: String): LocalDate? =
            DateOrder.entries.firstNotNullOfOrNull { readDate(text, it) }

        private val DAY_AND_MONTH = Regex("""(\d{1,2})[-/. ]+(?:de )?([a-z]{3,})\.?[-/, ]+(?:de )?(\d{2}|\d{4})""")
        private val MONTH_AND_DAY = Regex("""([a-z]{3,})\.?[-/ ]+(\d{1,2})[-/, ]+(\d{2}|\d{4})""")

        /** The beginning of each month in Spanish and in English. */
        private val MONTHS =
            listOf(
                "ene jan",
                "feb",
                "mar",
                "abr apr",
                "may",
                "jun",
                "jul",
                "ago aug",
                "sep set",
                "oct",
                "nov",
                "dic dec",
            ).flatMapIndexed { index, names -> names.split(' ').map { it to index + 1 } }
                .toMap()

        /** With the month in digits, in the given order, or in letters like `22-Dec-26` or `22 de diciembre de 2026`. */
        fun readDate(
            text: String,
            order: DateOrder,
        ): LocalDate? {
            BankStatement.readDate(text, order)?.let { return it }
            val plain = text.trim().plain()
            val (day, name, year) =
                DAY_AND_MONTH.matchEntire(plain)?.destructured?.toList()
                    ?: MONTH_AND_DAY.matchEntire(plain)?.destructured?.let { (name, day, year) ->
                        listOf(day, name, year)
                    }
                    ?: return null
            val month = MONTHS[name.take(3)] ?: return null
            return try {
                LocalDate.of(if (year.length == 2) 2000 + year.toInt() else year.toInt(), month, day.toInt())
            } catch (_: DateTimeException) {
                null
            }
        }

        private val CURRENCY = Regex("€|EUR|EUROS", RegexOption.IGNORE_CASE)

        /**
         * The number with all its decimals, or null. A separator that appears once is the decimal one, also in
         * `16,123`: a price has three decimals or more, unlike an amount. One that repeats separates thousands.
         */
        fun readPrice(text: String): BigDecimal? {
            val clean = text.replace(CURRENCY, "").replace("\u00A0", " ").trim()
            if (!Regex("""\d[\d.,' ]*""").matches(clean)) return null
            val last = clean.lastIndexOfAny(charArrayOf('.', ','))
            val hasDecimals = last >= 0 && clean.count { it == clean[last] } == 1
            val whole = (if (hasDecimals) clean.substring(0, last) else clean).filter(Char::isDigit)
            val decimals = if (hasDecimals) clean.substring(last + 1) else ""
            if (!decimals.all(Char::isDigit) || whole.length > 9 || decimals.length > 12) return null
            return BigDecimal("${whole.ifEmpty { "0" }}.${decimals.ifEmpty { "0" }}").takeIf { it.signum() > 0 }
        }
    }
}
