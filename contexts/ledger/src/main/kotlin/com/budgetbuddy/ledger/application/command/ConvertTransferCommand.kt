package com.budgetbuddy.ledger.application.command

import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.UserId

/** A transfer was an expense or an income: [transactionId] takes its place. */
data class ConvertTransferCommand(
    val transferId: TransferId,
    val userId: UserId,
    val transactionId: TransactionId,
    val data: TransactionData,
) : LedgerCommand<TransactionError>
