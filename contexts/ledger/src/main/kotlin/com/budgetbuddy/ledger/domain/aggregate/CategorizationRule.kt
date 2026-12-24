package com.budgetbuddy.ledger.domain.aggregate

import com.budgetbuddy.ledger.events.CategorizationRuleCreated
import com.budgetbuddy.ledger.events.CategorizationRuleDeleted
import com.budgetbuddy.ledger.events.CategorizationRuleEvent
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.CategorizationRuleMoved
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
// kordon:imports

/** "Contains MERCADONA → Food": the category of the imported transactions with a text. */
class CategorizationRule private constructor() : AggregateRoot<CategorizationRuleId, CategorizationRuleEvent>() {
    override lateinit var id: CategorizationRuleId
        private set
    lateinit var userId: UserId
        private set
    lateinit var categoryId: CategoryId
        private set
    private var deleted = false

    companion object {
        private val TEXT_LENGTH = 2..80

        fun create(
            id: CategorizationRuleId,
            userId: UserId,
            text: String,
            categoryId: CategoryId,
        ): Outcome<CategorizationRuleError, CategorizationRule> {
            val trimmed = text.trim()
            if (trimmed.length !in TEXT_LENGTH) return Outcome.Failure(CategorizationRuleError.InvalidText)
            val rule = CategorizationRule()
            rule.record(CategorizationRuleCreated(id, userId, trimmed, categoryId))
            return Outcome.Success(rule)
        }

        fun rebuild(history: List<CategorizationRuleEvent>): CategorizationRule {
            val rule = CategorizationRule()
            rule.loadFromHistory(history)
            return rule
        }
    }

    fun moveTo(newCategoryId: CategoryId) {
        if (!deleted && newCategoryId != categoryId) record(CategorizationRuleMoved(id, userId, newCategoryId))
    }

    /** The user chose another category for it. */
    fun changeCategory(newCategoryId: CategoryId): Outcome<CategorizationRuleError, Unit> {
        if (deleted) return Outcome.Failure(CategorizationRuleError.NotFound)
        moveTo(newCategoryId)
        return Outcome.Success(Unit)
    }

    fun delete(): Outcome<CategorizationRuleError, Unit> {
        if (deleted) return Outcome.Failure(CategorizationRuleError.NotFound)
        record(CategorizationRuleDeleted(id, userId))
        return Outcome.Success(Unit)
    }

    override fun apply(event: CategorizationRuleEvent) {
        when (event) {
            is CategorizationRuleCreated -> {
                id = event.categorizationRuleId
                userId = event.userId
                categoryId = event.categoryId
            }

            is CategorizationRuleMoved -> {
                categoryId = event.categoryId
            }

            is CategorizationRuleDeleted -> {
                deleted = true
            }
            // kordon:apply
        }
    }
}
