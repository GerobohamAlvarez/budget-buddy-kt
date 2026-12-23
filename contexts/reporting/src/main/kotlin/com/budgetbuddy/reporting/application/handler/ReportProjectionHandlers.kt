package com.budgetbuddy.reporting.application.handler

import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.TransactionDeleted
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.ledger.events.TransactionRestored
import com.budgetbuddy.ledger.events.TransactionUpdated
import com.budgetbuddy.reporting.application.port.ReportView
import com.budgetbuddy.sharedkernel.application.Projection

class TransactionReportHandler(
    private val view: ReportView,
) : Projection<TransactionEvent> {
    override val name = "reporting.totals"
    override val eventType = TransactionEvent::class

    override suspend fun reset() = view.clearTotals()

    override suspend fun handle(event: TransactionEvent) {
        when (event) {
            is TransactionRecorded -> {
                view.add(event.userId, event.details, 1)
            }

            is TransactionUpdated -> {
                view.add(event.userId, event.previous, -1)
                view.add(event.userId, event.details, 1)
            }

            is TransactionDeleted -> {
                view.add(event.userId, event.details, -1)
            }

            is TransactionRestored -> {
                view.add(event.userId, event.details, 1)
            }
        }
    }
}

class OpeningReportHandler(
    private val view: ReportView,
) : Projection<AccountOpened> {
    override val name = "reporting.openings"
    override val eventType = AccountOpened::class

    override suspend fun reset() = view.clearOpenings()

    override suspend fun handle(event: AccountOpened) = view.addOpening(event)
}
