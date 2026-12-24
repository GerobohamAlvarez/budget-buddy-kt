package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.ConvertTransferCommand
import com.budgetbuddy.ledger.domain.aggregate.Transaction
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.domain.repository.AccountRepository
import com.budgetbuddy.ledger.domain.repository.TransactionRepository
import com.budgetbuddy.ledger.domain.repository.TransferRepository
import com.budgetbuddy.ledger.events.TransactionOrigin
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.flatMap
import com.budgetbuddy.sharedkernel.domain.map

/** The transaction keeps the line of the statement, so importing it again still finds it. */
class ConvertTransferHandler(
    private val transfers: TransferRepository,
    private val transactions: TransactionRepository,
    private val accounts: AccountRepository,
    private val details: TransactionDetailsFactory,
) : CommandHandler<ConvertTransferCommand, TransactionError> {
    override val commandType = ConvertTransferCommand::class

    override suspend fun handle(command: ConvertTransferCommand): Outcome<TransactionError, Unit> {
        val transfer =
            transfers.loadOwned(command.transferId, command.userId)
                ?: return Outcome.Failure(TransactionError.NotFound)
        if (transactions.load(command.transactionId) != null) return Outcome.Failure(TransactionError.AlreadyExists)
        accounts.problemWith(command.userId, transfer.details)?.let { return Outcome.Failure(it.ofTransaction()) }
        val line = transfer.statementLine
        val origin = if (line == null) TransactionOrigin.MANUAL else TransactionOrigin.IMPORTED
        return details
            .create(command.userId, command.data)
            .flatMap {
                Transaction.record(
                    command.transactionId,
                    command.userId,
                    it,
                    origin,
                    statementLine = line,
                    replaced = transfer.id,
                )
            }.flatMap { transaction ->
                when (val deleted = transfer.delete()) {
                    is Outcome.Failure -> Outcome.Failure(deleted.error.ofTransaction())
                    is Outcome.Success -> Outcome.Success(transaction)
                }
            }.map {
                transactions.save(it)
                transfers.save(transfer)
            }
    }
}
