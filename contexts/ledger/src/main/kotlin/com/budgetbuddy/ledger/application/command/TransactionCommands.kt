package com.budgetbuddy.ledger.application.command

import java.time.LocalDate

import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

/** What the user fills in. The kind, expense or income, is the one of the category. */
data class TransactionData(
    val accountId: AccountId,
    val categoryId: CategoryId,
    val amount: Money,
    val date: LocalDate,
    val description: String,
)

data class RecordTransactionCommand(
    val transactionId: TransactionId,
    val userId: UserId,
    val data: TransactionData,
) : LedgerCommand<TransactionError>

data class UpdateTransactionCommand(
    val transactionId: TransactionId,
    val userId: UserId,
    val data: TransactionData,
) : LedgerCommand<TransactionError>

data class DeleteTransactionCommand(
    val transactionId: TransactionId,
    val userId: UserId,
) : LedgerCommand<TransactionError>

data class MarkTransactionPaidCommand(
    val transactionId: TransactionId,
    val userId: UserId,
) : LedgerCommand<TransactionError>

data class SkipOccurrenceCommand(
    val transactionId: TransactionId,
    val userId: UserId,
) : LedgerCommand<TransactionError>

/** Undoes the deletion of a transaction, or that it was skipped. */
data class RestoreTransactionCommand(
    val transactionId: TransactionId,
    val userId: UserId,
) : LedgerCommand<TransactionError>

/** Undoes the confirmation of a transaction that was pending. */
data class ReopenTransactionCommand(
    val transactionId: TransactionId,
    val userId: UserId,
) : LedgerCommand<TransactionError>

/** Moves several transactions to another category of their kind: all of them, or none if one cannot move. */
data class ReassignTransactionsCommand(
    val transactionIds: Set<TransactionId>,
    val userId: UserId,
    val categoryId: CategoryId,
) : LedgerCommand<TransactionError>

/** Records them all, or none if one is not valid. */
data class ImportTransactionsCommand(
    val userId: UserId,
    val transactions: Map<TransactionId, TransactionData>,
) : LedgerCommand<TransactionError>
