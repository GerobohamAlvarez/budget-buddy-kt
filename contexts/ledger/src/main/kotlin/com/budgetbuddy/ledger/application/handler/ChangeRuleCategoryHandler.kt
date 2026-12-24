package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.ChangeRuleCategoryCommand
import com.budgetbuddy.ledger.domain.aggregate.CategorizationRuleError
import com.budgetbuddy.ledger.domain.repository.CategorizationRuleRepository
import com.budgetbuddy.ledger.domain.repository.CategoryRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

class ChangeRuleCategoryHandler(
    private val rules: CategorizationRuleRepository,
    private val categories: CategoryRepository,
) : CommandHandler<ChangeRuleCategoryCommand, CategorizationRuleError> {
    override val commandType = ChangeRuleCategoryCommand::class

    override suspend fun handle(command: ChangeRuleCategoryCommand): Outcome<CategorizationRuleError, Unit> {
        val rule =
            rules.load(command.ruleId)?.takeIf { it.userId == command.userId }
                ?: return Outcome.Failure(CategorizationRuleError.NotFound)
        val category =
            categories.loadOwned(command.categoryId, command.userId)
                ?: return Outcome.Failure(CategorizationRuleError.CategoryNotFound)
        return rule.changeCategory(category.id).map { rules.save(rule) }
    }
}
