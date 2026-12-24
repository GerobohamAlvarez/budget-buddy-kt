package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.DeleteTransferCommand
import com.budgetbuddy.ledger.application.command.RecordTransferCommand
import com.budgetbuddy.ledger.application.command.RestoreTransferCommand
import com.budgetbuddy.ledger.application.command.UpdateTransferCommand
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.domain.aggregate.Transfer
import com.budgetbuddy.ledger.domain.aggregate.TransferError
import com.budgetbuddy.ledger.domain.repository.AccountRepository
import com.budgetbuddy.ledger.domain.repository.TransferRepository
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map

/** The problem with the accounts of a transfer, or null: both must be of the user and not archived. */
internal suspend fun AccountRepository.problemWith(
    userId: UserId,
    details: TransferDetails,
): TransferError? {
    val used = listOf(details.fromAccountId, details.toAccountId).map { loadOwned(it, userId) }
    return when {
        used.any { it == null } -> TransferError.AccountNotFound
        used.any { it?.isArchived == true } -> TransferError.AccountArchived
        else -> null
    }
}

/** The same problem, for who works with transactions that become transfers. */
internal fun TransferError.ofTransaction(): TransactionError =
    when (this) {
        TransferError.NotFound -> TransactionError.NotFound
        TransferError.AlreadyExists -> TransactionError.AlreadyExists
        TransferError.AccountNotFound -> TransactionError.AccountNotFound
        TransferError.AccountArchived -> TransactionError.AccountArchived
        TransferError.SameAccount -> TransactionError.SameAccount
        TransferError.InvalidAmount -> TransactionError.InvalidAmount
        TransferError.InvalidDescription -> TransactionError.InvalidDescription
    }

class RecordTransferHandler(
    private val transfers: TransferRepository,
    private val accounts: AccountRepository,
) : CommandHandler<RecordTransferCommand, TransferError> {
    override val commandType = RecordTransferCommand::class

    override suspend fun handle(command: RecordTransferCommand): Outcome<TransferError, Unit> {
        if (transfers.load(command.transferId) != null) return Outcome.Failure(TransferError.AlreadyExists)
        accounts.problemWith(command.userId, command.details)?.let { return Outcome.Failure(it) }
        return Transfer
            .record(command.transferId, command.userId, command.details)
            .map { transfers.save(it) }
    }
}

class UpdateTransferHandler(
    private val transfers: TransferRepository,
    private val accounts: AccountRepository,
) : CommandHandler<UpdateTransferCommand, TransferError> {
    override val commandType = UpdateTransferCommand::class

    override suspend fun handle(command: UpdateTransferCommand): Outcome<TransferError, Unit> {
        val transfer =
            transfers.loadOwned(command.transferId, command.userId) ?: return Outcome.Failure(TransferError.NotFound)
        accounts.problemWith(command.userId, transfer.details)?.let { return Outcome.Failure(it) }
        accounts.problemWith(command.userId, command.details)?.let { return Outcome.Failure(it) }
        return transfer.update(command.details).map { transfers.save(transfer) }
    }
}

class DeleteTransferHandler(
    private val transfers: TransferRepository,
    private val accounts: AccountRepository,
) : CommandHandler<DeleteTransferCommand, TransferError> {
    override val commandType = DeleteTransferCommand::class

    override suspend fun handle(command: DeleteTransferCommand): Outcome<TransferError, Unit> {
        val transfer =
            transfers.loadOwned(command.transferId, command.userId) ?: return Outcome.Failure(TransferError.NotFound)
        accounts.problemWith(command.userId, transfer.details)?.let { return Outcome.Failure(it) }
        return transfer.delete().map { transfers.save(transfer) }
    }
}

class RestoreTransferHandler(
    private val transfers: TransferRepository,
    private val accounts: AccountRepository,
) : CommandHandler<RestoreTransferCommand, TransferError> {
    override val commandType = RestoreTransferCommand::class

    override suspend fun handle(command: RestoreTransferCommand): Outcome<TransferError, Unit> {
        val transfer =
            transfers.loadOwned(command.transferId, command.userId) ?: return Outcome.Failure(TransferError.NotFound)
        accounts.problemWith(command.userId, transfer.details)?.let { return Outcome.Failure(it) }
        return transfer.restore().map { transfers.save(transfer) }
    }
}

/** The transfer, only if it belongs to [userId]. */
internal suspend fun TransferRepository.loadOwned(
    id: TransferId,
    userId: UserId,
): Transfer? = load(id)?.takeIf { it.userId == userId }
