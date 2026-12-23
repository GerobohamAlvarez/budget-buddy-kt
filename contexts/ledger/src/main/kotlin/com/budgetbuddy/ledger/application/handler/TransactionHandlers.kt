package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.DeleteTransactionCommand
import com.budgetbuddy.ledger.application.command.RecordTransactionCommand
import com.budgetbuddy.ledger.application.command.TransactionData
import com.budgetbuddy.ledger.application.command.UpdateTransactionCommand
import com.budgetbuddy.ledger.domain.aggregate.Transaction
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.domain.repository.AccountRepository
import com.budgetbuddy.ledger.domain.repository.CategoryRepository
import com.budgetbuddy.ledger.domain.repository.TransactionRepository
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionId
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
    private val details: TransactionDetailsFactory,
) : CommandHandler<UpdateTransactionCommand, TransactionError> {
    override val commandType = UpdateTransactionCommand::class

    override suspend fun handle(command: UpdateTransactionCommand): Outcome<TransactionError, Unit> {
        val transaction =
            transactions.loadOwned(command.transactionId, command.userId)
                ?: return Outcome.Failure(TransactionError.NotFound)
        return details
            .create(command.userId, command.data)
            .flatMap { transaction.update(it) }
            .map { transactions.save(transaction) }
    }
}

class DeleteTransactionHandler(
    private val transactions: TransactionRepository,
) : CommandHandler<DeleteTransactionCommand, TransactionError> {
    override val commandType = DeleteTransactionCommand::class

    override suspend fun handle(command: DeleteTransactionCommand): Outcome<TransactionError, Unit> {
        val transaction =
            transactions.loadOwned(command.transactionId, command.userId)
                ?: return Outcome.Failure(TransactionError.NotFound)
        return transaction.delete().map { transactions.save(transaction) }
    }
}

/** The transaction, only if it belongs to [userId]. */
internal suspend fun TransactionRepository.loadOwned(
    id: TransactionId,
    userId: UserId,
): Transaction? = load(id)?.takeIf { it.userId == userId }
