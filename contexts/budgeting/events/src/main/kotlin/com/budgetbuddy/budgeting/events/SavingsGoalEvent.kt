package com.budgetbuddy.budgeting.events

import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.Color
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.ValueObject

/** Events of `SavingsGoal`: an amount to have saved by a day. */
@Serializable
sealed interface SavingsGoalEvent : DomainEvent {
    val savingsGoalId: SavingsGoalId
    val userId: UserId
}

/**
 * With an account, what is saved is its balance; without one, it is [saved], that the user keeps up to date.
 * The goals created before they had an [icon] and a [color] have none.
 */
@Serializable
data class SavingsGoalDetails(
    val name: String,
    @Contextual val target: Money,
    @Contextual val dueOn: LocalDate,
    @Contextual val saved: Money,
    @Contextual val accountId: AccountId? = null,
    val icon: GoalIcon? = null,
    val color: Color? = null,
) : ValueObject

@Serializable
@SerialName("budgeting.SavingsGoalCreated.v1")
data class SavingsGoalCreated(
    @Contextual override val savingsGoalId: SavingsGoalId,
    @Contextual override val userId: UserId,
    val details: SavingsGoalDetails,
) : SavingsGoalEvent

@Serializable
@SerialName("budgeting.SavingsGoalChanged.v1")
data class SavingsGoalChanged(
    @Contextual override val savingsGoalId: SavingsGoalId,
    @Contextual override val userId: UserId,
    val details: SavingsGoalDetails,
) : SavingsGoalEvent

@Serializable
@SerialName("budgeting.SavingsGoalDeleted.v1")
data class SavingsGoalDeleted(
    @Contextual override val savingsGoalId: SavingsGoalId,
    @Contextual override val userId: UserId,
) : SavingsGoalEvent
