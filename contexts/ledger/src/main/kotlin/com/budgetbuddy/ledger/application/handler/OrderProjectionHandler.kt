package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.sharedkernel.application.Projection

/** The orders of the funds move the money of the account that pays them. */
class OrderProjectionHandler(
    private val view: LedgerView,
) : Projection<FundEvent> {
    override val name = "ledger.orders"
    override val eventType = FundEvent::class

    override suspend fun reset() = view.clearOrders()

    override suspend fun handle(event: FundEvent) = view.apply(event)
}
