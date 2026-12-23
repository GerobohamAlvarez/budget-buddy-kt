package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.ChangeCategoryColorCommand
import com.budgetbuddy.ledger.application.command.CreateCategoryCommand
import com.budgetbuddy.ledger.application.command.DeleteCategoryCommand
import com.budgetbuddy.ledger.application.command.RenameCategoryCommand
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.RecurrenceView
import com.budgetbuddy.ledger.application.port.RuleView
import com.budgetbuddy.ledger.domain.aggregate.Category
import com.budgetbuddy.ledger.domain.aggregate.CategoryError
import com.budgetbuddy.ledger.domain.repository.CategorizationRuleRepository
import com.budgetbuddy.ledger.domain.repository.CategoryRepository
import com.budgetbuddy.ledger.domain.repository.RecurrenceRepository
import com.budgetbuddy.ledger.domain.repository.TransactionRepository
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map

class CreateCategoryHandler(
    private val categories: CategoryRepository,
    private val view: LedgerView,
) : CommandHandler<CreateCategoryCommand, CategoryError> {
    override val commandType = CreateCategoryCommand::class

    override suspend fun handle(command: CreateCategoryCommand): Outcome<CategoryError, Unit> {
        if (categories.load(command.categoryId) != null) return Outcome.Failure(CategoryError.AlreadyExists)
        if (view.isNameTaken(command.userId, command.kind, command.name)) {
            return Outcome.Failure(CategoryError.DuplicatedName)
        }
        return Category
            .create(command.categoryId, command.userId, command.name, command.kind, command.color, command.icon)
            .map { categories.save(it) }
    }
}

class RenameCategoryHandler(
    private val categories: CategoryRepository,
    private val view: LedgerView,
) : CommandHandler<RenameCategoryCommand, CategoryError> {
    override val commandType = RenameCategoryCommand::class

    override suspend fun handle(command: RenameCategoryCommand): Outcome<CategoryError, Unit> {
        val category =
            categories.loadOwned(command.categoryId, command.userId)
                ?: return Outcome.Failure(CategoryError.NotFound)
        if (view.isNameTaken(command.userId, category.kind, command.name, except = category.id)) {
            return Outcome.Failure(CategoryError.DuplicatedName)
        }
        return category.rename(command.name).map { categories.save(category) }
    }
}

class ChangeCategoryColorHandler(
    private val categories: CategoryRepository,
) : CommandHandler<ChangeCategoryColorCommand, CategoryError> {
    override val commandType = ChangeCategoryColorCommand::class

    override suspend fun handle(command: ChangeCategoryColorCommand): Outcome<CategoryError, Unit> {
        val category =
            categories.loadOwned(command.categoryId, command.userId)
                ?: return Outcome.Failure(CategoryError.NotFound)
        return category.changeColor(command.color).map { categories.save(category) }
    }
}

/** Deletes a category after moving its transactions, recurrences and rules to another one. */
class DeleteCategoryHandler(
    private val categories: CategoryRepository,
    private val transactions: TransactionRepository,
    private val recurrences: RecurrenceRepository,
    private val rules: CategorizationRuleRepository,
    private val view: LedgerView,
    private val recurrenceView: RecurrenceView,
    private val ruleView: RuleView,
) : CommandHandler<DeleteCategoryCommand, CategoryError> {
    override val commandType = DeleteCategoryCommand::class

    override suspend fun handle(command: DeleteCategoryCommand): Outcome<CategoryError, Unit> {
        val category =
            categories.loadOwned(command.categoryId, command.userId)
                ?: return Outcome.Failure(CategoryError.NotFound)
        val transactionIds = view.transactionsOf(command.userId, category.id)
        val recurrenceIds =
            recurrenceView.of(command.userId).filter { it.details.categoryId == category.id }.map { it.recurrenceId }
        val ruleIds = ruleView.of(command.userId).filter { it.categoryId == category.id }.map { it.ruleId }
        if (transactionIds.isNotEmpty() || recurrenceIds.isNotEmpty() || ruleIds.isNotEmpty()) {
            val replacement = command.replacementId ?: return Outcome.Failure(CategoryError.InUse)
            if (!isValid(replacement, category)) return Outcome.Failure(CategoryError.InvalidReplacement)
            transactionIds.mapNotNull { transactions.load(it) }.forEach {
                it.reassign(replacement)
                transactions.save(it)
            }
            recurrenceIds.mapNotNull { recurrences.load(it) }.forEach {
                it.reassign(replacement)
                recurrences.save(it)
            }
            ruleIds.mapNotNull { rules.load(it) }.forEach {
                it.moveTo(replacement)
                rules.save(it)
            }
        }
        category.delete()
        categories.save(category)
        return Outcome.Success(Unit)
    }

    private suspend fun isValid(
        replacement: CategoryId,
        category: Category,
    ): Boolean = replacement != category.id && categories.loadOwned(replacement, category.userId)?.kind == category.kind
}

/** The category, only if it belongs to [userId]. */
internal suspend fun CategoryRepository.loadOwned(
    id: CategoryId,
    userId: UserId,
): Category? = load(id)?.takeIf { it.userId == userId && !it.isDeleted }

private suspend fun LedgerView.isNameTaken(
    userId: UserId,
    kind: TransactionKind,
    name: String,
    except: CategoryId? = null,
): Boolean = categories(userId, kind).any { it.categoryId != except && it.name.equals(name.trim(), ignoreCase = true) }
