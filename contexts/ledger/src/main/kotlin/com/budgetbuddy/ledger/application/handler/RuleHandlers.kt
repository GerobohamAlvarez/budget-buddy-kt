package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.CreateRuleCommand
import com.budgetbuddy.ledger.application.command.DeleteRuleCommand
import com.budgetbuddy.ledger.application.port.RuleView
import com.budgetbuddy.ledger.domain.aggregate.CategorizationRule
import com.budgetbuddy.ledger.domain.aggregate.CategorizationRuleError
import com.budgetbuddy.ledger.domain.repository.CategorizationRuleRepository
import com.budgetbuddy.ledger.domain.repository.CategoryRepository
import com.budgetbuddy.ledger.events.CategorizationRuleEvent
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.Projection
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

class CreateRuleHandler(
    private val rules: CategorizationRuleRepository,
    private val categories: CategoryRepository,
    private val view: RuleView,
) : CommandHandler<CreateRuleCommand, CategorizationRuleError> {
    override val commandType = CreateRuleCommand::class

    override suspend fun handle(command: CreateRuleCommand): Outcome<CategorizationRuleError, Unit> {
        if (rules.load(command.ruleId) != null) return Outcome.Failure(CategorizationRuleError.AlreadyExists)
        if (categories.loadOwned(command.categoryId, command.userId) == null) {
            return Outcome.Failure(CategorizationRuleError.CategoryNotFound)
        }
        if (view.of(command.userId).any { it.text.equals(command.text.trim(), ignoreCase = true) }) {
            return Outcome.Failure(CategorizationRuleError.DuplicatedText)
        }
        return CategorizationRule
            .create(command.ruleId, command.userId, command.text, command.categoryId)
            .map { rules.save(it) }
    }
}

class DeleteRuleHandler(
    private val rules: CategorizationRuleRepository,
) : CommandHandler<DeleteRuleCommand, CategorizationRuleError> {
    override val commandType = DeleteRuleCommand::class

    override suspend fun handle(command: DeleteRuleCommand): Outcome<CategorizationRuleError, Unit> {
        val rule =
            rules.load(command.ruleId)?.takeIf { it.userId == command.userId }
                ?: return Outcome.Failure(CategorizationRuleError.NotFound)
        return rule.delete().map { rules.save(rule) }
    }
}

class RuleProjectionHandler(
    private val view: RuleView,
) : Projection<CategorizationRuleEvent> {
    override val name = "ledger.rules"
    override val eventType = CategorizationRuleEvent::class

    override suspend fun reset() = view.clear()

    override suspend fun handle(event: CategorizationRuleEvent) = view.apply(event)
}
