package com.budgetbuddy.ledger.application.handler

import java.time.Clock
import java.time.LocalDate

import com.budgetbuddy.ledger.application.port.AccountView
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.MovementKey
import com.budgetbuddy.ledger.application.port.MovementPage
import com.budgetbuddy.ledger.application.port.MovementView
import com.budgetbuddy.ledger.application.port.RecurrenceRecord
import com.budgetbuddy.ledger.application.port.RecurrenceView
import com.budgetbuddy.ledger.application.port.RuleRecord
import com.budgetbuddy.ledger.application.port.RuleView
import com.budgetbuddy.ledger.application.query.CountTransactionsQuery
import com.budgetbuddy.ledger.application.query.ExportMovementsQuery
import com.budgetbuddy.ledger.application.query.FindTransactionQuery
import com.budgetbuddy.ledger.application.query.ListAccountsQuery
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.application.query.ListMovementsQuery
import com.budgetbuddy.ledger.application.query.ListRecurrencesQuery
import com.budgetbuddy.ledger.application.query.ListRulesQuery
import com.budgetbuddy.ledger.application.query.ReviewStatementQuery
import com.budgetbuddy.ledger.application.query.ReviewedRow
import com.budgetbuddy.ledger.application.query.UsersWithDueOccurrencesQuery
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.UserId

class ListAccountsHandler(
    private val view: LedgerView,
) : QueryHandler<ListAccountsQuery, List<AccountView>> {
    override val queryType = ListAccountsQuery::class

    override suspend fun handle(query: ListAccountsQuery) = view.accounts(query.userId)
}

class ListCategoriesHandler(
    private val view: LedgerView,
) : QueryHandler<ListCategoriesQuery, List<CategoryView>> {
    override val queryType = ListCategoriesQuery::class

    override suspend fun handle(query: ListCategoriesQuery) = view.categories(query.userId, query.kind)
}

class ListMovementsHandler(
    private val view: LedgerView,
) : QueryHandler<ListMovementsQuery, MovementPage> {
    override val queryType = ListMovementsQuery::class

    override suspend fun handle(query: ListMovementsQuery) =
        view.movements(query.userId, query.filter, query.limit.coerceIn(1, MAX_LIMIT), query.offset.coerceAtLeast(0))

    private companion object {
        const val MAX_LIMIT = 200
    }
}

class ExportMovementsHandler(
    private val view: LedgerView,
) : QueryHandler<ExportMovementsQuery, List<MovementView>> {
    override val queryType = ExportMovementsQuery::class

    override suspend fun handle(query: ExportMovementsQuery) =
        view.movements(query.userId, query.filter, limit = Int.MAX_VALUE, offset = 0).items
}

class FindTransactionHandler(
    private val view: LedgerView,
) : QueryHandler<FindTransactionQuery, MovementView?> {
    override val queryType = FindTransactionQuery::class

    override suspend fun handle(query: FindTransactionQuery) = view.transaction(query.userId, query.transactionId)
}

class CountTransactionsHandler(
    private val view: LedgerView,
) : QueryHandler<CountTransactionsQuery, Map<CategoryId, Int>> {
    override val queryType = CountTransactionsQuery::class

    override suspend fun handle(query: CountTransactionsQuery) = view.transactionCounts(query.userId)
}

class ListRecurrencesHandler(
    private val view: RecurrenceView,
) : QueryHandler<ListRecurrencesQuery, List<RecurrenceRecord>> {
    override val queryType = ListRecurrencesQuery::class

    override suspend fun handle(query: ListRecurrencesQuery) = view.of(query.userId)
}

class UsersWithDueOccurrencesHandler(
    private val view: RecurrenceView,
    private val clock: Clock,
) : QueryHandler<UsersWithDueOccurrencesQuery, List<UserId>> {
    override val queryType = UsersWithDueOccurrencesQuery::class

    override suspend fun handle(query: UsersWithDueOccurrencesQuery) = view.usersWithDue(LocalDate.now(clock))
}

class ListRulesHandler(
    private val view: RuleView,
) : QueryHandler<ListRulesQuery, List<RuleRecord>> {
    override val queryType = ListRulesQuery::class

    override suspend fun handle(query: ListRulesQuery) = view.of(query.userId)
}

/**
 * A movement of the account only makes one row a duplicate: two equal coffees on a day are two movements.
 * If several rules fit, the one with the longest text wins; the category must suit the sign of the amount.
 */
class ReviewStatementHandler(
    private val view: LedgerView,
    private val rules: RuleView,
) : QueryHandler<ReviewStatementQuery, List<ReviewedRow>?> {
    override val queryType = ReviewStatementQuery::class

    override suspend fun handle(query: ReviewStatementQuery): List<ReviewedRow>? {
        if (view.accounts(query.userId).none { it.accountId == query.accountId }) return null
        if (query.rows.isEmpty()) return emptyList()
        val dates = query.rows.map { it.date }
        val stored =
            view
                .keysOf(query.accountId, dates.min(), dates.max())
                .groupingBy { it }
                .eachCount()
                .toMutableMap()
        val kinds = view.categories(query.userId).associate { it.categoryId to it.kind }
        val byLength = rules.of(query.userId).sortedByDescending { it.text.length }
        return query.rows.map { row ->
            val key = MovementKey(row.date, row.signedMinor)
            val left = stored[key] ?: 0
            if (left > 0) stored[key] = left - 1
            val kind = if (row.signedMinor < 0) TransactionKind.EXPENSE else TransactionKind.INCOME
            ReviewedRow(
                isDuplicated = left > 0,
                rule =
                    byLength.firstOrNull {
                        kinds[it.categoryId] == kind && row.description.contains(it.text, ignoreCase = true)
                    },
            )
        }
    }
}
