package com.budgetbuddy.ledger.application.command

import com.budgetbuddy.ledger.domain.aggregate.TransferError
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.UserId

data class RecordTransferCommand(
    val transferId: TransferId,
    val userId: UserId,
    val details: TransferDetails,
) : LedgerCommand<TransferError>

data class UpdateTransferCommand(
    val transferId: TransferId,
    val userId: UserId,
    val details: TransferDetails,
) : LedgerCommand<TransferError>

data class DeleteTransferCommand(
    val transferId: TransferId,
    val userId: UserId,
) : LedgerCommand<TransferError>

/** Undoes the deletion of a transfer. */
data class RestoreTransferCommand(
    val transferId: TransferId,
    val userId: UserId,
) : LedgerCommand<TransferError>
