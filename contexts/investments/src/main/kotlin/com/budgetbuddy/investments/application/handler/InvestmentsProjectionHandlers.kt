package com.budgetbuddy.investments.application.handler

import com.budgetbuddy.investments.application.port.InvestmentsView
import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.sharedkernel.application.Projection

class FundProjectionHandler(
    private val view: InvestmentsView,
) : Projection<FundEvent> {
    override val name = "investments.funds"
    override val eventType = FundEvent::class

    override suspend fun reset() = view.clearFunds()

    override suspend fun handle(event: FundEvent) = view.apply(event)
}

class PayingAccountProjectionHandler(
    private val view: InvestmentsView,
) : Projection<AccountEvent> {
    override val name = "investments.accounts"
    override val eventType = AccountEvent::class

    override suspend fun reset() = view.clearAccounts()

    override suspend fun handle(event: AccountEvent) = view.apply(event)
}
