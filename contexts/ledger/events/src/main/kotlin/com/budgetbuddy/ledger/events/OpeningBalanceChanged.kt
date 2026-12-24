package com.budgetbuddy.ledger.events

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

/** The account started with [openingBalance], and not with what was said before. The day it was opened stays. */
@Serializable
@SerialName("ledger.OpeningBalanceChanged.v1")
data class OpeningBalanceChanged(
    @Contextual override val accountId: AccountId,
    @Contextual override val userId: UserId,
    @Contextual val openingBalance: Money,
) : AccountEvent
