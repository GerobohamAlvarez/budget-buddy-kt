package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.CategoryCreated
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransferEvent
import com.budgetbuddy.sharedkernel.application.Projection

class AccountProjectionHandler(
    private val view: LedgerView,
) : Projection<AccountEvent> {
    override val name = "ledger.accounts"
    override val eventType = AccountEvent::class

    override suspend fun reset() = view.clearAccounts()

    override suspend fun handle(event: AccountEvent) = view.apply(event)
}

class CategoryProjectionHandler(
    private val view: LedgerView,
) : Projection<CategoryEvent> {
    override val name = "ledger.categories"
    override val version = 2
    override val eventType = CategoryEvent::class

    override suspend fun reset() = view.clearCategories()

    override suspend fun handle(event: CategoryEvent) {
        val old = event is CategoryCreated && event.icon == null
        view.apply(if (old) event.copy(icon = DefaultCategory.iconOf(event.name)) else event)
    }
}

class TransactionProjectionHandler(
    private val view: LedgerView,
) : Projection<TransactionEvent> {
    override val name = "ledger.transactions"
    override val eventType = TransactionEvent::class

    override suspend fun reset() = view.clearTransactions()

    override suspend fun handle(event: TransactionEvent) = view.apply(event)
}

class TransferProjectionHandler(
    private val view: LedgerView,
) : Projection<TransferEvent> {
    override val name = "ledger.transfers"
    override val eventType = TransferEvent::class

    override suspend fun reset() = view.clearTransfers()

    override suspend fun handle(event: TransferEvent) = view.apply(event)
}
