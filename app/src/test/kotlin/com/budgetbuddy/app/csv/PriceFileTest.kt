package com.budgetbuddy.app.csv

import java.math.BigDecimal
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

import org.junit.jupiter.api.Test

class PriceFileTest {
    private fun read(text: String) = assertNotNull(PriceFile.read(text.toByteArray()))

    private fun PriceFile.found() =
        lines(columns(null, null)).map {
            Triple(it.isin, it.date?.toString(), it.price?.toPlainString())
        }

    @Test
    fun `reads the file of the web of a fund, with months in letters and other columns`() {
        val file =
            read(
                "iShares Developed World\nAs Of,Shares Outstanding,NAV per Share\n" +
                    "\"22-Dec-26\",\"1,234,567.00\",\"16.123\"\n\"21-Dec-26\",\"1,234,000.00\",\"16.087\"\n",
            )
        assertEquals(PriceColumns(0, 2, null), file.columns(null, null))
        assertEquals(listOf(Triple(null, "2026-12-22", "16.123"), Triple(null, "2026-12-21", "16.087")), file.found())
    }

    @Test
    fun `reads decimal commas and the ISIN of each row`() {
        val file = read("ISIN;Fecha;Valor liquidativo\nIE000ZYRH0Q7;22/12/2026;16,123 €\n;21/12/2026;-\n")
        assertEquals(
            listOf(Triple("IE000ZYRH0Q7", "2026-12-22", "16.123"), Triple(null, "2026-12-21", null)),
            file.found(),
        )
    }

    @Test
    fun `the columns that the user chooses win`() {
        val file = read("Fecha;Compra;Venta\n22/12/2026;16,5;15,5\n")
        assertEquals(PriceColumns(0, 2, null), file.columns(null, 2))
        assertEquals(
            "15.5",
            file
                .lines(file.columns(null, 2))
                .single()
                .price
                ?.toPlainString(),
        )
    }

    @Test
    fun `a price keeps all its decimals`() {
        mapOf(
            "16,123" to "16.123",
            "16.123" to "16.123",
            "1.234,56" to "1234.56",
            "1,234.5678" to "1234.5678",
            "1.234.567" to "1234567.0",
            "EUR 100" to "100.0",
        ).forEach { (text, expected) -> assertEquals(BigDecimal(expected), PriceFile.readPrice(text), text) }
        listOf("", "-3", "0", "abc", "12-Dec-26", "N/A").forEach { assertNull(PriceFile.readPrice(it), it) }
    }

    @Test
    fun `reads months in letters in Spanish and in English`() {
        val day = LocalDate.of(2026, 1, 5)
        listOf("5-Jan-26", "05 ene 2026", "5 de enero de 2026", "Jan 5, 2026", "05/ene./2026", "05/01/2026").forEach {
            assertEquals(day, PriceFile.readDate(it, DateOrder.DAY_FIRST), it)
        }
        listOf("31-Feb-26", "5-Foo-26", "Enero 2026", "").forEach {
            assertNull(PriceFile.readDate(it, DateOrder.DAY_FIRST), it)
        }
    }

    @Test
    fun `a file without a table is not read`() = assertNull(PriceFile.read("hello".toByteArray()))
}
