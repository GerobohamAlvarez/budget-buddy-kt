package com.budgetbuddy.ledger.events

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.UserId

/** Events of `CategorizationRule`: which category gets an imported transaction by its description. */
@Serializable
sealed interface CategorizationRuleEvent : DomainEvent {
    val categorizationRuleId: CategorizationRuleId
    val userId: UserId
}

@Serializable
@SerialName("ledger.CategorizationRuleCreated.v1")
data class CategorizationRuleCreated(
    @Contextual override val categorizationRuleId: CategorizationRuleId,
    @Contextual override val userId: UserId,
    val text: String,
    @Contextual val categoryId: CategoryId,
) : CategorizationRuleEvent

@Serializable
@SerialName("ledger.CategorizationRuleMoved.v1")
data class CategorizationRuleMoved(
    @Contextual override val categorizationRuleId: CategorizationRuleId,
    @Contextual override val userId: UserId,
    @Contextual val categoryId: CategoryId,
) : CategorizationRuleEvent

@Serializable
@SerialName("ledger.CategorizationRuleDeleted.v1")
data class CategorizationRuleDeleted(
    @Contextual override val categorizationRuleId: CategorizationRuleId,
    @Contextual override val userId: UserId,
) : CategorizationRuleEvent
