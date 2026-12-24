package com.budgetbuddy.ledger.application.command

import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.UserId

/** An expense or an income was a transfer: [transferId] takes its place. */
data class ConvertTransactionCommand(
    val transactionId: TransactionId,
    val userId: UserId,
    val transferId: TransferId,
    val details: TransferDetails,
) : LedgerCommand<TransactionError>
