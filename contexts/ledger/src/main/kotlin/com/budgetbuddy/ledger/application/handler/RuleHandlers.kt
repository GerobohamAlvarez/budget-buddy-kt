package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.ApplyRuleCommand
import com.budgetbuddy.ledger.application.command.CreateRuleCommand
import com.budgetbuddy.ledger.application.command.DeleteRuleCommand
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.MovementFilter
import com.budgetbuddy.ledger.application.port.RuleRecord
import com.budgetbuddy.ledger.application.port.RuleView
import com.budgetbuddy.ledger.application.query.CountRuleMatchesQuery
import com.budgetbuddy.ledger.domain.aggregate.CategorizationRule
import com.budgetbuddy.ledger.domain.aggregate.CategorizationRuleError
import com.budgetbuddy.ledger.domain.repository.CategorizationRuleRepository
import com.budgetbuddy.ledger.domain.repository.CategoryRepository
import com.budgetbuddy.ledger.domain.repository.TransactionRepository
import com.budgetbuddy.ledger.events.CategorizationRuleEvent
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.Projection
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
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

/** The rules of a user. If several fit, the one with the longest text wins, as it says more. */
class RuleBook(
    rules: List<RuleRecord>,
    categories: List<CategoryView>,
) {
    private val byLength = rules.sortedByDescending { it.text.length }
    private val kinds = categories.associate { it.categoryId to it.kind }

    fun ruleFor(
        kind: TransactionKind,
        description: String,
    ): RuleRecord? =
        byLength.firstOrNull { kinds[it.categoryId] == kind && description.contains(it.text, ignoreCase = true) }
}

/** The stored transactions that a rule would change. */
class RuleMatches(
    private val view: LedgerView,
    private val rules: RuleView,
) {
    suspend fun of(
        userId: UserId,
        ruleId: CategorizationRuleId,
    ): List<TransactionId> {
        val all = rules.of(userId)
        val rule = all.firstOrNull { it.ruleId == ruleId } ?: return emptyList()
        val book = RuleBook(all, view.categories(userId))
        val archived = view.accounts(userId).filter { it.archived }.map { it.accountId }
        return view
            .movements(userId, MovementFilter(text = rule.text), limit = Int.MAX_VALUE, offset = 0)
            .items
            .filter { movement ->
                val category = movement.category ?: return@filter false
                category.categoryId != rule.categoryId &&
                    movement.account.accountId !in archived &&
                    book.ruleFor(category.kind, movement.description) == rule
            }.map { TransactionId(it.id) }
    }
}

class CountRuleMatchesHandler(
    private val matches: RuleMatches,
) : QueryHandler<CountRuleMatchesQuery, Int> {
    override val queryType = CountRuleMatchesQuery::class

    override suspend fun handle(query: CountRuleMatchesQuery) = matches.of(query.userId, query.ruleId).size
}

class ApplyRuleHandler(
    private val rules: CategorizationRuleRepository,
    private val transactions: TransactionRepository,
    private val matches: RuleMatches,
) : CommandHandler<ApplyRuleCommand, CategorizationRuleError> {
    override val commandType = ApplyRuleCommand::class

    override suspend fun handle(command: ApplyRuleCommand): Outcome<CategorizationRuleError, Unit> {
        val rule =
            rules.load(command.ruleId)?.takeIf { it.userId == command.userId }
                ?: return Outcome.Failure(CategorizationRuleError.NotFound)
        matches.of(command.userId, command.ruleId).forEach { id ->
            val transaction = transactions.load(id) ?: return@forEach
            transaction.reassign(rule.categoryId).map { transactions.save(transaction) }
        }
        return Outcome.Success(Unit)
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
