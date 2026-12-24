package com.budgetbuddy.ledger.application.command

import java.time.LocalDate

import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.StatementLine
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.Currency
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

/** Records a purchase divided between categories: one transaction for each of [parts], all of one kind. */
data class RecordSplitCommand(
    val userId: UserId,
    val parts: Map<TransactionId, TransactionData>,
) : LedgerCommand<TransactionError>

/** Divides a transaction: it keeps [first], and each of [others] is a new one. */
data class SplitTransactionCommand(
    val transactionId: TransactionId,
    val userId: UserId,
    val first: TransactionData,
    val others: Map<TransactionId, TransactionData>,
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

/** What a line of a statement becomes. */
sealed interface ImportTarget {
    /** An expense or an income; the category must be of the kind that the sign of the amount says. */
    data class Categorized(
        val transactionId: TransactionId,
        val categoryId: CategoryId,
    ) : ImportTarget

    /** Money that goes to [otherAccountId], or comes from it if the amount is positive. */
    data class Transferred(
        val transferId: TransferId,
        val otherAccountId: AccountId,
    ) : ImportTarget
}

/**
 * @property occurrence which one it is, from 1, of the equal lines of its statement.
 * @property repeated the user knows that the line was already imported, and wants it again.
 */
data class ImportedLine(
    val line: StatementLine,
    val target: ImportTarget,
    val occurrence: Int = 1,
    val repeated: Boolean = false,
)

/** Records every line, or none if one is not valid or was already imported. */
data class ImportTransactionsCommand(
    val userId: UserId,
    val currency: Currency,
    val lines: List<ImportedLine>,
) : LedgerCommand<TransactionError>
