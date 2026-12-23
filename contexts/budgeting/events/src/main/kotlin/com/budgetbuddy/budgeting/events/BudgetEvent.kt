package com.budgetbuddy.budgeting.events

import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

/** Events of `Budget`: the monthly limit of an expense category. */
@Serializable
sealed interface BudgetEvent : DomainEvent {
    val budgetId: BudgetId
    val userId: UserId
    val categoryId: CategoryId
}

/** From the month of [from] on, until another event changes it, the limit is [limit]. */
@Serializable
@SerialName("budgeting.BudgetSet.v1")
data class BudgetSet(
    @Contextual override val budgetId: BudgetId,
    @Contextual override val userId: UserId,
    @Contextual override val categoryId: CategoryId,
    @Contextual val limit: Money,
    @Contextual val from: LocalDate,
) : BudgetEvent

/** From the month of [from] on there is no limit. */
@Serializable
@SerialName("budgeting.BudgetRemoved.v1")
data class BudgetRemoved(
    @Contextual override val budgetId: BudgetId,
    @Contextual override val userId: UserId,
    @Contextual override val categoryId: CategoryId,
    @Contextual val from: LocalDate,
) : BudgetEvent
