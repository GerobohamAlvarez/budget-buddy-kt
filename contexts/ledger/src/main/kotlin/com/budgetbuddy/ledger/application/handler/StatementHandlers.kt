package com.budgetbuddy.ledger.application.handler

import kotlin.math.absoluteValue

import com.budgetbuddy.ledger.application.command.ImportTarget
import com.budgetbuddy.ledger.application.command.ImportTransactionsCommand
import com.budgetbuddy.ledger.application.command.ImportedLine
import com.budgetbuddy.ledger.application.command.TransactionData
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.MovementKey
import com.budgetbuddy.ledger.application.port.RuleView
import com.budgetbuddy.ledger.application.query.ReviewStatementQuery
import com.budgetbuddy.ledger.application.query.ReviewedRow
import com.budgetbuddy.ledger.domain.aggregate.Transaction
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.domain.aggregate.Transfer
import com.budgetbuddy.ledger.domain.aggregate.TransferError
import com.budgetbuddy.ledger.domain.repository.AccountRepository
import com.budgetbuddy.ledger.domain.repository.TransactionRepository
import com.budgetbuddy.ledger.domain.repository.TransferRepository
import com.budgetbuddy.ledger.events.StatementLine
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionOrigin
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.flatMap

/** Days between the date the user typed, or a recurrence had, and the one of the bank for them to be the same. */
private const val NEARBY_DAYS = 3L

private val StatementLine.kind get() = if (signedMinor < 0) TransactionKind.EXPENSE else TransactionKind.INCOME

/** How many times each of [lines] was imported. The movement may have been edited or deleted since. */
private suspend fun LedgerView.timesImported(lines: List<StatementLine>): Map<StatementLine, Int> {
    val account = lines.firstOrNull()?.accountId ?: return emptyMap()
    return statementLines(account, lines.minOf { it.date }, lines.maxOf { it.date }).groupingBy { it }.eachCount()
}

/**
 * A row is a duplicate if its line was already imported, or if the account has a movement of that day and amount that
 * did not come from a statement. Each of them only makes one row a duplicate: two equal coffees on a day are two
 * movements. The category must suit the sign of the amount.
 */
class ReviewStatementHandler(
    private val view: LedgerView,
    private val rules: RuleView,
) : QueryHandler<ReviewStatementQuery, List<ReviewedRow>?> {
    override val queryType = ReviewStatementQuery::class

    override suspend fun handle(query: ReviewStatementQuery): List<ReviewedRow>? {
        if (view.accounts(query.userId).none { it.accountId == query.accountId }) return null
        if (query.rows.isEmpty()) return emptyList()
        val lines = query.rows.map { StatementLine(query.accountId, it.date, it.signedMinor, it.description.trim()) }
        val times = view.timesImported(lines)
        val seen = mutableMapOf<StatementLine, Int>()
        val occurrences = lines.map { seen.merge(it, 1, Int::plus)!! }
        val unmatched = Unmatched(view, lines)
        // The certain ones of every row go first, so a doubtful one does not take the movement of another.
        val duplicated =
            lines.mapIndexed { i, line -> occurrences[i] <= (times[line] ?: 0) || unmatched.takeSameDay(line) }
        val book = RuleBook(rules.of(query.userId), view.categories(query.userId))
        return lines.mapIndexed { i, line ->
            ReviewedRow(
                isDuplicated = duplicated[i],
                rule = book.ruleFor(line.kind, line.description),
                occurrence = occurrences[i],
                similarOn = if (duplicated[i]) null else unmatched.takeNearby(line)?.date,
            )
        }
    }

    /** The movements of the account that no line of a statement explains yet. */
    private class Unmatched private constructor(
        private val movements: MutableList<MovementKey>,
    ) {
        fun takeSameDay(line: StatementLine): Boolean = movements.remove(MovementKey(line.date, line.signedMinor))

        fun takeNearby(line: StatementLine): MovementKey? =
            movements
                .filter { it.signedMinor == line.signedMinor && it.daysTo(line) <= NEARBY_DAYS }
                .minByOrNull { it.daysTo(line) }
                ?.also { movements.remove(it) }

        private fun MovementKey.daysTo(line: StatementLine) = (date.toEpochDay() - line.date.toEpochDay()).absoluteValue

        companion object {
            suspend operator fun invoke(
                view: LedgerView,
                lines: List<StatementLine>,
            ): Unmatched {
                val from = lines.minOf { it.date }.minusDays(NEARBY_DAYS)
                val to = lines.maxOf { it.date }.plusDays(NEARBY_DAYS)
                return Unmatched(view.keysOf(lines.first().accountId, from, to).toMutableList())
            }
        }
    }
}

class ImportTransactionsHandler(
    private val transactions: TransactionRepository,
    private val transfers: TransferRepository,
    private val accounts: AccountRepository,
    private val details: TransactionDetailsFactory,
    private val view: LedgerView,
) : CommandHandler<ImportTransactionsCommand, TransactionError> {
    override val commandType = ImportTransactionsCommand::class

    override suspend fun handle(command: ImportTransactionsCommand): Outcome<TransactionError, Unit> {
        val newTransactions = mutableListOf<Transaction>()
        val newTransfers = mutableListOf<Transfer>()
        command.lines.forEach { imported ->
            val outcome =
                when (val target = imported.target) {
                    is ImportTarget.Categorized -> {
                        transaction(command.userId, command.currency, imported.line, target)
                            .flatMap { Outcome.Success(newTransactions.add(it)) }
                    }

                    is ImportTarget.Transferred -> {
                        transfer(command.userId, command.currency, imported.line, target)
                            .flatMap { Outcome.Success(newTransfers.add(it)) }
                    }
                }
            if (outcome is Outcome.Failure) return outcome
        }
        if (command.lines.anyAlreadyImported()) return Outcome.Failure(TransactionError.AlreadyImported)
        newTransactions.forEach { transactions.save(it) }
        newTransfers.forEach { transfers.save(it) }
        return Outcome.Success(Unit)
    }

    /** The statement was reviewed a while ago: the same lines may have been imported since then. */
    private suspend fun List<ImportedLine>.anyAlreadyImported(): Boolean =
        groupBy { it.line.accountId }.values.any { ofAccount ->
            val times = view.timesImported(ofAccount.map { it.line })
            ofAccount.any { !it.repeated && it.occurrence <= (times[it.line] ?: 0) }
        }

    private suspend fun transaction(
        userId: UserId,
        currency: Currency,
        line: StatementLine,
        target: ImportTarget.Categorized,
    ): Outcome<TransactionError, Transaction> {
        if (transactions.load(target.transactionId) != null) return Outcome.Failure(TransactionError.AlreadyExists)
        val amount = Money(line.signedMinor.absoluteValue, currency)
        val data = TransactionData(line.accountId, target.categoryId, amount, line.date, line.description)
        return details.create(userId, data).flatMap {
            if (it.kind == line.kind) {
                Transaction.record(
                    target.transactionId,
                    userId,
                    it,
                    TransactionOrigin.IMPORTED,
                    statementLine = line,
                )
            } else {
                Outcome.Failure(TransactionError.CategoryNotFound)
            }
        }
    }

    private suspend fun transfer(
        userId: UserId,
        currency: Currency,
        line: StatementLine,
        target: ImportTarget.Transferred,
    ): Outcome<TransactionError, Transfer> {
        if (transfers.load(target.transferId) != null) return Outcome.Failure(TransactionError.AlreadyExists)
        val sends = line.signedMinor < 0
        val details =
            TransferDetails(
                if (sends) line.accountId else target.otherAccountId,
                if (sends) target.otherAccountId else line.accountId,
                Money(line.signedMinor.absoluteValue, currency),
                line.date,
                line.description,
            )
        accounts.problemWith(userId, details)?.let { return Outcome.Failure(it.ofLine()) }
        return when (val outcome = Transfer.record(target.transferId, userId, details, line)) {
            is Outcome.Success -> outcome
            is Outcome.Failure -> Outcome.Failure(outcome.error.ofLine())
        }
    }

    private fun TransferError.ofLine(): TransactionError =
        when (this) {
            TransferError.NotFound -> TransactionError.NotFound
            TransferError.AlreadyExists -> TransactionError.AlreadyExists
            TransferError.AccountNotFound -> TransactionError.AccountNotFound
            TransferError.AccountArchived -> TransactionError.AccountArchived
            TransferError.SameAccount -> TransactionError.SameAccount
            TransferError.InvalidAmount -> TransactionError.InvalidAmount
            TransferError.InvalidDescription -> TransactionError.InvalidDescription
        }
}
