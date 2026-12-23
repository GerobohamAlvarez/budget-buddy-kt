package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.port.AccountView
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.TransactionPage
import com.budgetbuddy.ledger.application.query.ListAccountsQuery
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.application.query.ListTransactionsQuery
import com.budgetbuddy.sharedkernel.application.QueryHandler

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

class ListTransactionsHandler(
    private val view: LedgerView,
) : QueryHandler<ListTransactionsQuery, TransactionPage> {
    override val queryType = ListTransactionsQuery::class

    override suspend fun handle(query: ListTransactionsQuery) =
        view.transactions(query.userId, query.filter, query.limit.coerceIn(1, MAX_LIMIT), query.offset.coerceAtLeast(0))

    private companion object {
        const val MAX_LIMIT = 200
    }
}
