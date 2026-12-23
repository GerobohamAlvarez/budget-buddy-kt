package com.budgetbuddy.ledger.domain.aggregate

import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.events.CategorizationRuleCreated
import com.budgetbuddy.ledger.events.CategorizationRuleDeleted
import com.budgetbuddy.ledger.events.CategorizationRuleEvent
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.CategorizationRuleMoved
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse
import com.budgetbuddy.sharedkernel.testing.AggregateTest

class CategorizationRuleTest :
    AggregateTest<CategorizationRule, CategorizationRuleEvent>(CategorizationRule::rebuild) {
    private val id = CategorizationRuleId("rule")
    private val ana = UserId("ana")
    private val food = CategoryId("food")
    private val created = CategorizationRuleCreated(id, ana, "MERCADONA", food)

    @Test
    fun `needs a text of 2 to 80 characters`() {
        creating { CategorizationRule.create(id, ana, " MERCADONA ", food).getOrElse { error("$it") } }
            .thenEvents(created)
        for (text in listOf("", " a ", "x".repeat(81))) {
            assertEquals(
                Outcome.Failure(CategorizationRuleError.InvalidText),
                CategorizationRule.create(id, ana, text, food),
            )
        }
    }

    @Test
    fun `moves to another category and is deleted once`() {
        val home = CategoryId("home")
        val deleted = CategorizationRuleDeleted(id, ana)
        given(created).`when` { it.moveTo(home) }.thenEvents(CategorizationRuleMoved(id, ana, home))
        given(created).`when` { it.moveTo(food) }.thenNoEvents()
        given(created).`when` { it.delete() }.thenEvents(deleted)
        given(created, deleted).`when` { it.delete() }.thenFailure(CategorizationRuleError.NotFound)
    }
}
