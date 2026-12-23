package com.budgetbuddy.app.csv

import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

import org.junit.jupiter.api.Test

class BankStatementTest {
    private fun read(text: String) = BankStatement.read(text.toByteArray())!!

    @Test
    fun `reads amounts as banks write them`() {
        val amounts =
            mapOf(
                "1.234,56" to 123_456L,
                "-1,234.56" to -123_456L,
                "\u221212,5 €" to -1_250L,
                "+3" to 300L,
                "1.234" to 123_400L,
                "1.234.567,89" to 123_456_789L,
                "12,00-" to -1_200L,
                "EUR 0,05" to 5L,
            )
        amounts.forEach { (text, cents) -> assertEquals(cents, BankStatement.readAmount(text), text) }
        for (text in listOf("", "abc", "12/01/2026", "9".repeat(20))) assertNull(BankStatement.readAmount(text), text)
    }

    @Test
    fun `reads dates in the chosen order`() {
        val expected = LocalDate.of(2026, 2, 3)
        assertEquals(expected, BankStatement.readDate("03/02/2026", DateOrder.DAY_FIRST))
        assertEquals(expected, BankStatement.readDate("3-2-26", DateOrder.DAY_FIRST))
        assertEquals(expected, BankStatement.readDate("02/03/2026", DateOrder.MONTH_FIRST))
        assertEquals(expected, BankStatement.readDate("2026-02-03 10:15:00", DateOrder.YEAR_FIRST))
        assertNull(BankStatement.readDate("31/02/2026", DateOrder.DAY_FIRST))
    }

    @Test
    fun `guesses the columns without a header`() {
        val statement = read("2026-02-03,Coffee,-1.50\n2026-02-04,\"Bread, milk\",-3.00\n")
        val columns = statement.columns(StatementColumns())
        assertEquals(StatementColumns(0, 1, 2), columns)
        assertEquals(DateOrder.YEAR_FIRST, statement.dateOrder(0))
        assertEquals("Bread, milk", statement.rows.last()[1])
    }

    @Test
    fun `skips the lines around the table and knows the order of the dates`() {
        val statement =
            read("Cuenta;ES00\n\nImporte;Descripci\u00f3n;Fecha valor\n-1,00;A;12/31/2025\n2,00;B;01/02/2026\nFin\n")
        assertEquals(StatementColumns(2, 1, 0), statement.columns(StatementColumns()))
        assertEquals(DateOrder.MONTH_FIRST, statement.dateOrder(2))
        assertEquals(2, statement.rows.size)
    }

    @Test
    fun `a title with as many cells as the table is not its header`() {
        val statement = read("Cuenta ES00;;\n;;\nFecha;Concepto;Importe\n01/12/2025;A;1,00\n")
        assertEquals(listOf("Fecha", "Concepto", "Importe"), statement.header)
        assertEquals(1, statement.rows.size)
    }

    @Test
    fun `a text without a table is not a statement`() = assertNull(BankStatement.read("Hello\nworld".toByteArray()))
}
