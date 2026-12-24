package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.DeleteTransactionCommand
import com.budgetbuddy.ledger.application.command.ImportTransactionsCommand
import com.budgetbuddy.ledger.application.command.MarkTransactionPaidCommand
import com.budgetbuddy.ledger.application.command.ReassignTransactionsCommand
import com.budgetbuddy.ledger.application.command.RecordSplitCommand
import com.budgetbuddy.ledger.application.command.RecordTransactionCommand
import com.budgetbuddy.ledger.application.command.ReopenTransactionCommand
import com.budgetbuddy.ledger.application.command.RestoreTransactionCommand
import com.budgetbuddy.ledger.application.command.SkipOccurrenceCommand
import com.budgetbuddy.ledger.application.command.SplitTransactionCommand
import com.budgetbuddy.ledger.application.command.TransactionData
import com.budgetbuddy.ledger.application.command.UpdateTransactionCommand
import com.budgetbuddy.ledger.domain.aggregate.Transaction
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.domain.repository.AccountRepository
import com.budgetbuddy.ledger.domain.repository.CategoryRepository
import com.budgetbuddy.ledger.domain.repository.TransactionRepository
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionOrigin
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.flatMap
import com.budgetbuddy.sharedkernel.domain.map

/** Checks that the account and the category of a transaction are of its user, and completes its details. */
class TransactionDetailsFactory(
    private val accounts: AccountRepository,
    private val categories: CategoryRepository,
) {
    suspend fun create(
        userId: UserId,
        data: TransactionData,
    ): Outcome<TransactionError, TransactionDetails> {
        val account =
            accounts.loadOwned(data.accountId, userId) ?: return Outcome.Failure(TransactionError.AccountNotFound)
        if (account.isArchived) return Outcome.Failure(TransactionError.AccountArchived)
        val category =
            categories.loadOwned(data.categoryId, userId) ?: return Outcome.Failure(TransactionError.CategoryNotFound)
        return Outcome.Success(
            TransactionDetails(account.id, category.id, category.kind, data.amount, data.date, data.description),
        )
    }
}

class RecordTransactionHandler(
    private val transactions: TransactionRepository,
    private val details: TransactionDetailsFactory,
) : CommandHandler<RecordTransactionCommand, TransactionError> {
    override val commandType = RecordTransactionCommand::class

    override suspend fun handle(command: RecordTransactionCommand): Outcome<TransactionError, Unit> {
        if (transactions.load(command.transactionId) != null) return Outcome.Failure(TransactionError.AlreadyExists)
        return details
            .create(command.userId, command.data)
            .flatMap { Transaction.record(command.transactionId, command.userId, it) }
            .map { transactions.save(it) }
    }
}

class UpdateTransactionHandler(
    private val transactions: TransactionRepository,
    private val accounts: AccountRepository,
    private val details: TransactionDetailsFactory,
) : CommandHandler<UpdateTransactionCommand, TransactionError> {
    override val commandType = UpdateTransactionCommand::class

    override suspend fun handle(command: UpdateTransactionCommand): Outcome<TransactionError, Unit> {
        val transaction =
            transactions.loadOwned(command.transactionId, command.userId)
                ?: return Outcome.Failure(TransactionError.NotFound)
        if (accounts.isArchived(transaction.details.accountId)) return Outcome.Failure(TransactionError.AccountArchived)
        return details
            .create(command.userId, command.data)
            .flatMap { transaction.update(it) }
            .map { transactions.save(transaction) }
    }
}

class DeleteTransactionHandler(
    private val transactions: TransactionRepository,
    private val accounts: AccountRepository,
) : CommandHandler<DeleteTransactionCommand, TransactionError> {
    override val commandType = DeleteTransactionCommand::class

    override suspend fun handle(command: DeleteTransactionCommand): Outcome<TransactionError, Unit> {
        val transaction =
            transactions.loadOwned(command.transactionId, command.userId)
                ?: return Outcome.Failure(TransactionError.NotFound)
        if (accounts.isArchived(transaction.details.accountId)) return Outcome.Failure(TransactionError.AccountArchived)
        return transaction.delete().map { transactions.save(transaction) }
    }
}

class MarkTransactionPaidHandler(
    private val transactions: TransactionRepository,
) : CommandHandler<MarkTransactionPaidCommand, TransactionError> {
    override val commandType = MarkTransactionPaidCommand::class

    override suspend fun handle(command: MarkTransactionPaidCommand): Outcome<TransactionError, Unit> {
        val transaction =
            transactions.loadOwned(command.transactionId, command.userId)
                ?: return Outcome.Failure(TransactionError.NotFound)
        return transaction.markPaid().map { transactions.save(transaction) }
    }
}

class SkipOccurrenceHandler(
    private val transactions: TransactionRepository,
) : CommandHandler<SkipOccurrenceCommand, TransactionError> {
    override val commandType = SkipOccurrenceCommand::class

    override suspend fun handle(command: SkipOccurrenceCommand): Outcome<TransactionError, Unit> {
        val transaction =
            transactions.loadOwned(command.transactionId, command.userId)
                ?: return Outcome.Failure(TransactionError.NotFound)
        return transaction.skip().map { transactions.save(transaction) }
    }
}

/** What it uses must still be there: the category may have been deleted meanwhile, or the account archived. */
class RestoreTransactionHandler(
    private val transactions: TransactionRepository,
    private val accounts: AccountRepository,
    private val categories: CategoryRepository,
) : CommandHandler<RestoreTransactionCommand, TransactionError> {
    override val commandType = RestoreTransactionCommand::class

    override suspend fun handle(command: RestoreTransactionCommand): Outcome<TransactionError, Unit> {
        val transaction =
            transactions.loadOwned(command.transactionId, command.userId)
                ?: return Outcome.Failure(TransactionError.NotFound)
        if (accounts.isArchived(transaction.details.accountId)) return Outcome.Failure(TransactionError.AccountArchived)
        if (categories.loadOwned(transaction.details.categoryId, command.userId) == null) {
            return Outcome.Failure(TransactionError.CategoryNotFound)
        }
        return transaction.restore().map { transactions.save(transaction) }
    }
}

class ReopenTransactionHandler(
    private val transactions: TransactionRepository,
    private val accounts: AccountRepository,
) : CommandHandler<ReopenTransactionCommand, TransactionError> {
    override val commandType = ReopenTransactionCommand::class

    override suspend fun handle(command: ReopenTransactionCommand): Outcome<TransactionError, Unit> {
        val transaction =
            transactions.loadOwned(command.transactionId, command.userId)
                ?: return Outcome.Failure(TransactionError.NotFound)
        if (accounts.isArchived(transaction.details.accountId)) return Outcome.Failure(TransactionError.AccountArchived)
        return transaction.reopen().map { transactions.save(transaction) }
    }
}

/** Records the parts of a purchase after the first one, or says why one of them is not valid. */
class PurchaseSplitter(
    private val transactions: TransactionRepository,
    private val details: TransactionDetailsFactory,
) {
    suspend fun divide(
        first: Transaction,
        others: Map<TransactionId, TransactionData>,
    ): Outcome<TransactionError, Unit> {
        if (others.isEmpty()) return Outcome.Failure(TransactionError.InvalidSplit)
        val parts =
            others.map { (id, data) ->
                if (transactions.load(id) != null) return Outcome.Failure(TransactionError.AlreadyExists)
                val part =
                    details.create(first.userId, data).flatMap {
                        if (it.kind == first.details.kind) {
                            first.splitOff(id, it)
                        } else {
                            Outcome.Failure(TransactionError.WrongKind)
                        }
                    }
                when (part) {
                    is Outcome.Success -> part.value
                    is Outcome.Failure -> return part
                }
            }
        (listOf(first) + parts).forEach { transactions.save(it) }
        return Outcome.Success(Unit)
    }
}

class RecordSplitHandler(
    private val transactions: TransactionRepository,
    private val details: TransactionDetailsFactory,
    private val splitter: PurchaseSplitter,
) : CommandHandler<RecordSplitCommand, TransactionError> {
    override val commandType = RecordSplitCommand::class

    override suspend fun handle(command: RecordSplitCommand): Outcome<TransactionError, Unit> {
        val (id, data) =
            command.parts.entries.firstOrNull() ?: return Outcome.Failure(TransactionError.InvalidSplit)
        if (transactions.load(id) != null) return Outcome.Failure(TransactionError.AlreadyExists)
        return details
            .create(command.userId, data)
            .flatMap { Transaction.record(id, command.userId, it) }
            .flatMap { splitter.divide(it, command.parts - id) }
    }
}

class SplitTransactionHandler(
    private val transactions: TransactionRepository,
    private val accounts: AccountRepository,
    private val details: TransactionDetailsFactory,
    private val splitter: PurchaseSplitter,
) : CommandHandler<SplitTransactionCommand, TransactionError> {
    override val commandType = SplitTransactionCommand::class

    override suspend fun handle(command: SplitTransactionCommand): Outcome<TransactionError, Unit> {
        val transaction =
            transactions.loadOwned(command.transactionId, command.userId)
                ?: return Outcome.Failure(TransactionError.NotFound)
        if (accounts.isArchived(transaction.details.accountId)) return Outcome.Failure(TransactionError.AccountArchived)
        return details
            .create(command.userId, command.first)
            .flatMap { transaction.update(it) }
            .flatMap { splitter.divide(transaction, command.others) }
    }
}

class ReassignTransactionsHandler(
    private val transactions: TransactionRepository,
    private val accounts: AccountRepository,
    private val categories: CategoryRepository,
) : CommandHandler<ReassignTransactionsCommand, TransactionError> {
    override val commandType = ReassignTransactionsCommand::class

    override suspend fun handle(command: ReassignTransactionsCommand): Outcome<TransactionError, Unit> {
        val category =
            categories.loadOwned(command.categoryId, command.userId)
                ?: return Outcome.Failure(TransactionError.CategoryNotFound)
        val moved =
            command.transactionIds.map { id ->
                val transaction =
                    transactions.loadOwned(id, command.userId) ?: return Outcome.Failure(TransactionError.NotFound)
                val details = transaction.details
                if (details.kind != category.kind) return Outcome.Failure(TransactionError.WrongKind)
                if (accounts.isArchived(details.accountId)) return Outcome.Failure(TransactionError.AccountArchived)
                val outcome = transaction.reassign(category.id)
                if (outcome is Outcome.Failure) return outcome
                transaction
            }
        moved.forEach { transactions.save(it) }
        return Outcome.Success(Unit)
    }
}

class ImportTransactionsHandler(
    private val transactions: TransactionRepository,
    private val details: TransactionDetailsFactory,
) : CommandHandler<ImportTransactionsCommand, TransactionError> {
    override val commandType = ImportTransactionsCommand::class

    override suspend fun handle(command: ImportTransactionsCommand): Outcome<TransactionError, Unit> {
        val imported =
            command.transactions.map { (id, data) ->
                if (transactions.load(id) != null) return Outcome.Failure(TransactionError.AlreadyExists)
                val transaction =
                    details
                        .create(command.userId, data)
                        .flatMap { Transaction.record(id, command.userId, it, TransactionOrigin.IMPORTED) }
                when (transaction) {
                    is Outcome.Success -> transaction.value
                    is Outcome.Failure -> return transaction
                }
            }
        imported.forEach { transactions.save(it) }
        return Outcome.Success(Unit)
    }
}

internal suspend fun AccountRepository.isArchived(id: AccountId): Boolean = load(id)?.isArchived == true

/** The transaction, only if it belongs to [userId]. */
internal suspend fun TransactionRepository.loadOwned(
    id: TransactionId,
    userId: UserId,
): Transaction? = load(id)?.takeIf { it.userId == userId }
