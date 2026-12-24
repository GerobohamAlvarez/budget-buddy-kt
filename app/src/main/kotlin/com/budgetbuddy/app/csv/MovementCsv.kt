package com.budgetbuddy.app.csv

import java.io.StringWriter
import java.math.BigDecimal

import org.apache.commons.csv.CSVFormat

import com.budgetbuddy.ledger.application.port.MovementKind
import com.budgetbuddy.ledger.application.port.MovementView
import com.budgetbuddy.sharedkernel.domain.Currency

/** Movements as CSV, with amounts that have a sign and a decimal point. */
object MovementCsv {
    private val HEADER =
        listOf(
            "date",
            "kind",
            "account",
            "to_account",
            "category",
            "description",
            "amount",
            "currency",
            "status",
            "origin",
        )

    fun write(
        movements: List<MovementView>,
        currency: Currency,
    ): String {
        val text = StringWriter()
        // The mark makes spreadsheets read it as UTF-8.
        text.append('\uFEFF')
        CSVFormat.DEFAULT.print(text).use { csv ->
            csv.printRecord(HEADER)
            for (movement in movements) {
                csv.printRecord(
                    movement.date,
                    movement.kind.name.lowercase(),
                    safe(movement.account.name),
                    safe(movement.transferTo?.name.orEmpty()),
                    safe(movement.category?.name.orEmpty()),
                    safe(movement.description),
                    amount(movement),
                    currency.name,
                    movement.status.name.lowercase(),
                    movement.origin.name.lowercase(),
                )
            }
        }
        return text.toString()
    }

    private fun amount(movement: MovementView): String {
        val sign = if (movement.kind == MovementKind.EXPENSE || movement.kind == MovementKind.BUY) "-" else ""
        return sign + BigDecimal.valueOf(movement.amountMinor, 2).toPlainString()
    }

    /** A spreadsheet would run a text that starts like a formula, so it gets an apostrophe before. */
    private fun safe(text: String): String = if (text.firstOrNull() in "=+-@\t\r".toList()) "'$text" else text
}
