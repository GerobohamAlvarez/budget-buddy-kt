package com.budgetbuddy.ledger.application.command

import com.budgetbuddy.ledger.application.query.CountRuleMatchesQuery
import com.budgetbuddy.ledger.domain.aggregate.CategorizationRuleError
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.domain.UserId

data class CreateRuleCommand(
    val ruleId: CategorizationRuleId,
    val userId: UserId,
    val text: String,
    val categoryId: CategoryId,
) : LedgerCommand<CategorizationRuleError>

data class DeleteRuleCommand(
    val ruleId: CategorizationRuleId,
    val userId: UserId,
) : LedgerCommand<CategorizationRuleError>

/** Gives the category of the rule to the transactions that were already there, as [CountRuleMatchesQuery] counts them. */
data class ApplyRuleCommand(
    val ruleId: CategorizationRuleId,
    val userId: UserId,
) : LedgerCommand<CategorizationRuleError>
