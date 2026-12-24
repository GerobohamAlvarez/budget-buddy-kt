package com.budgetbuddy.investments.domain.entity

import java.time.LocalDate

import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.ledger.events.AccountId

/** An order of a fund, charged to, or paid into, [accountId]. */
data class FundOrder(
    val orderId: OrderId,
    val accountId: AccountId,
    val details: OrderDetails,
) {
    /**
     * The day that counts for the taxes: which units are sold first and the year of each sale. It is the only place
     * that chooses it: to use the day of the charge, return only [OrderDetails.date].
     */
    val taxDate: LocalDate get() = details.executedOn ?: details.date
}
