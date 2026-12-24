package com.budgetbuddy.investments.domain.entity

import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.ledger.events.AccountId

/** An order of a fund, charged to, or paid into, [accountId]. */
data class FundOrder(
    val orderId: OrderId,
    val accountId: AccountId,
    val details: OrderDetails,
)
