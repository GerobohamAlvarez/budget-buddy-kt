package com.budgetbuddy.ledger.application.port

import com.budgetbuddy.ledger.events.CategorizationRuleEvent
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.domain.UserId

data class RuleRecord(
    val ruleId: CategorizationRuleId,
    val text: String,
    val categoryId: CategoryId,
)

/** Read model of the categorization rules. */
interface RuleView {
    suspend fun apply(event: CategorizationRuleEvent)

    suspend fun clear()

    /** By text. */
    suspend fun of(userId: UserId): List<RuleRecord>
}
