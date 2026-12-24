package com.budgetbuddy.investments

import java.time.LocalDate

import com.budgetbuddy.investments.application.port.FundRecord
import com.budgetbuddy.investments.application.port.InvestmentsView
import com.budgetbuddy.investments.application.port.OrderRecord
import com.budgetbuddy.investments.application.port.PayingAccount
import com.budgetbuddy.investments.events.DatedPrice
import com.budgetbuddy.investments.events.FundChanged
import com.budgetbuddy.investments.events.FundCreated
import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderCorrected
import com.budgetbuddy.investments.events.OrderDeleted
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.OrderRecorded
import com.budgetbuddy.investments.events.PriceDeleted
import com.budgetbuddy.investments.events.PricesLoaded
import com.budgetbuddy.investments.events.UnitPrice
import com.budgetbuddy.ledger.events.AccountArchived
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountRenamed
import com.budgetbuddy.ledger.events.AccountRestored
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.OpeningBalanceChanged
import com.budgetbuddy.sharedkernel.domain.UserId

/** [InvestmentsView] in memory, to test the context without a database. */
class InMemoryInvestmentsView : InvestmentsView {
    private class Stored(
        val userId: UserId,
        var record: FundRecord,
    ) {
        val orders = linkedMapOf<OrderId, OrderRecord>()
        val prices = sortedMapOf<LocalDate, UnitPrice>()
    }

    private val funds = linkedMapOf<FundId, Stored>()
    private val accounts = mutableMapOf<AccountId, PayingAccount>()

    override suspend fun apply(event: FundEvent) {
        val id = event.fundId
        when (event) {
            is FundCreated -> {
                funds[id] = Stored(event.userId, FundRecord(id, event.details))
            }

            is FundChanged -> {
                funds.getValue(id).record = FundRecord(id, event.details)
            }

            is OrderRecorded -> {
                funds.getValue(id).orders[event.orderId] = OrderRecord(event.orderId, event.accountId, event.details)
            }

            is OrderCorrected -> {
                funds.getValue(id).orders[event.orderId] = OrderRecord(event.orderId, event.accountId, event.details)
            }

            is OrderDeleted -> {
                funds.getValue(id).orders -= event.orderId
            }

            is PricesLoaded -> {
                event.prices.forEach { funds.getValue(id).prices[it.date] = it.price }
            }

            is PriceDeleted -> {
                funds.getValue(id).prices -= event.date
            }
        }
    }

    override suspend fun clearFunds() = funds.clear()

    override suspend fun apply(event: AccountEvent) {
        when (event) {
            is AccountOpened -> {
                accounts[event.accountId] =
                    PayingAccount(event.userId, event.type == AccountType.INVESTMENT, isArchived = false)
            }

            is AccountArchived -> {
                accounts.computeIfPresent(event.accountId) { _, account -> account.copy(isArchived = true) }
            }

            is AccountRestored -> {
                accounts.computeIfPresent(event.accountId) { _, account -> account.copy(isArchived = false) }
            }

            is AccountRenamed, is OpeningBalanceChanged -> {}
        }
    }

    override suspend fun clearAccounts() = accounts.clear()

    override suspend fun account(id: AccountId) = accounts[id]

    private fun of(userId: UserId) = funds.values.filter { it.userId == userId }

    override suspend fun funds(userId: UserId) = of(userId).map { it.record }.sortedBy { it.details.name.lowercase() }

    override suspend fun orders(userId: UserId) =
        of(userId).filter { it.orders.isNotEmpty() }.associate { it.record.fundId to it.orders.values.toList() }

    override suspend fun prices(userId: UserId) =
        of(userId).associate { fund -> fund.record.fundId to fund.prices.map { DatedPrice(it.key, it.value) } }
}
