package com.budgetbuddy.ledger.events

import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.ValueObject

/** Events of `Account`. */
@Serializable
sealed interface AccountEvent : DomainEvent {
    val accountId: AccountId
    val userId: UserId
}

@Serializable
@SerialName("ledger.AccountOpened.v1")
data class AccountOpened(
    @Contextual override val accountId: AccountId,
    @Contextual override val userId: UserId,
    val name: String,
    val type: AccountType,
    @Contextual val openingBalance: Money,
    @Contextual val openedOn: LocalDate,
) : AccountEvent

@Serializable
@SerialName("ledger.AccountRenamed.v1")
data class AccountRenamed(
    @Contextual override val accountId: AccountId,
    @Contextual override val userId: UserId,
    val name: String,
) : AccountEvent

/** The account no longer takes part in new transactions; its history stays. */
@Serializable
@SerialName("ledger.AccountArchived.v1")
data class AccountArchived(
    @Contextual override val accountId: AccountId,
    @Contextual override val userId: UserId,
) : AccountEvent

@Serializable
@SerialName("ledger.AccountRestored.v1")
data class AccountRestored(
    @Contextual override val accountId: AccountId,
    @Contextual override val userId: UserId,
) : AccountEvent

enum class AccountType : ValueObject {
    BANK,
    CASH,
    CARD,
    SAVINGS,
    INVESTMENT,
}
