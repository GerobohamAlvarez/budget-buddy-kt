package com.budgetbuddy.app.persistence

import com.budgetbuddy.ledger.application.port.RuleRecord
import com.budgetbuddy.ledger.application.port.RuleView
import com.budgetbuddy.ledger.events.CategorizationRuleCreated
import com.budgetbuddy.ledger.events.CategorizationRuleDeleted
import com.budgetbuddy.ledger.events.CategorizationRuleEvent
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.CategorizationRuleMoved
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.domain.UserId

class JdbcRuleView(
    private val database: Database,
) : RuleView {
    override suspend fun apply(event: CategorizationRuleEvent) {
        val id = event.categorizationRuleId.value
        when (event) {
            is CategorizationRuleCreated -> {
                database.execute(
                    "INSERT INTO categorization_rules (rule_id, user_id, text, category_id) VALUES (?, ?, ?, ?)",
                    id,
                    event.userId.value,
                    event.text,
                    event.categoryId.value,
                )
            }

            is CategorizationRuleMoved -> {
                database.execute(
                    "UPDATE categorization_rules SET category_id = ? WHERE rule_id = ?",
                    event.categoryId.value,
                    id,
                )
            }

            is CategorizationRuleDeleted -> {
                database.execute("DELETE FROM categorization_rules WHERE rule_id = ?", id)
            }
        }
    }

    override suspend fun clear() {
        database.execute("TRUNCATE categorization_rules")
    }

    override suspend fun of(userId: UserId): List<RuleRecord> =
        database.query(
            "SELECT * FROM categorization_rules WHERE user_id = ? ORDER BY lower(text), rule_id",
            userId.value,
        ) { row ->
            RuleRecord(
                CategorizationRuleId(row.getString("rule_id")),
                row.getString("text"),
                CategoryId(row.getString("category_id")),
            )
        }
}
