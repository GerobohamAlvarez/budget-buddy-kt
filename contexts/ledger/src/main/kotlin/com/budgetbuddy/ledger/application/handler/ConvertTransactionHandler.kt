package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.ConvertTransactionCommand
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.domain.aggregate.Transfer
import com.budgetbuddy.ledger.domain.repository.AccountRepository
import com.budgetbuddy.ledger.domain.repository.TransactionRepository
import com.budgetbuddy.ledger.domain.repository.TransferRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

/** The transfer keeps the line of the statement, so importing it again still finds it. */
class ConvertTransactionHandler(
    private val transactions: TransactionRepository,
    private val transfers: TransferRepository,
    private val accounts: AccountRepository,
) : CommandHandler<ConvertTransactionCommand, TransactionError> {
    override val commandType = ConvertTransactionCommand::class

    override suspend fun handle(command: ConvertTransactionCommand): Outcome<TransactionError, Unit> {
        val transaction =
            transactions.loadOwned(command.transactionId, command.userId)
                ?: return Outcome.Failure(TransactionError.NotFound)
        if (accounts.isArchived(transaction.details.accountId)) return Outcome.Failure(TransactionError.AccountArchived)
        if (transfers.load(command.transferId) != null) return Outcome.Failure(TransactionError.AlreadyExists)
        accounts.problemWith(command.userId, command.details)?.let { return Outcome.Failure(it.ofTransaction()) }
        val recorded =
            Transfer.record(
                command.transferId,
                command.userId,
                command.details,
                transaction.statementLine,
                transaction.id,
            )
        return when (recorded) {
            is Outcome.Failure -> {
                Outcome.Failure(recorded.error.ofTransaction())
            }

            is Outcome.Success -> {
                transaction.giveWay().map {
                    transfers.save(recorded.value)
                    transactions.save(transaction)
                }
            }
        }
    }
}
