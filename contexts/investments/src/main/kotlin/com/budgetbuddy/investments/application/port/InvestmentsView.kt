package com.budgetbuddy.investments.application.port

import com.budgetbuddy.investments.events.DatedPrice
import com.budgetbuddy.investments.events.FundDetails
import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.domain.UserId

data class FundRecord(
    val fundId: FundId,
    val details: FundDetails,
)

/** An order charged to, or paid into, [accountId]. */
data class OrderRecord(
    val orderId: OrderId,
    val accountId: AccountId,
    val details: OrderDetails,
)

/** An account of the ledger as a fund needs it. */
data class PayingAccount(
    val userId: UserId,
    val isForInvestments: Boolean,
    val isArchived: Boolean,
)

/** Read model of the funds, their orders and their prices, and of the accounts that can pay for them. */
interface InvestmentsView {
    suspend fun apply(event: FundEvent)

    suspend fun clearFunds()

    suspend fun apply(event: AccountEvent)

    suspend fun clearAccounts()

    suspend fun account(id: AccountId): PayingAccount?

    /** By name. */
    suspend fun funds(userId: UserId): List<FundRecord>

    /** In the order they were recorded. */
    suspend fun orders(userId: UserId): Map<FundId, List<OrderRecord>>

    /** Of every fund of the user, the oldest first. */
    suspend fun prices(userId: UserId): Map<FundId, List<DatedPrice>>
}
