package com.budgetbuddy.ledger.application.command

import com.budgetbuddy.ledger.domain.aggregate.CategorizationRuleError
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.domain.UserId

/** From now on what the rule fits goes to another category; what is stored stays until the rule is applied. */
data class ChangeRuleCategoryCommand(
    val ruleId: CategorizationRuleId,
    val userId: UserId,
    val categoryId: CategoryId,
) : LedgerCommand<CategorizationRuleError>
