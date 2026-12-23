package com.budgetbuddy.ledger.application.query

import com.budgetbuddy.ledger.application.port.AccountView
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.port.TransactionFilter
import com.budgetbuddy.ledger.application.port.TransactionPage
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.UserId

data class ListAccountsQuery(
    val userId: UserId,
) : LedgerQuery<List<AccountView>>

data class ListCategoriesQuery(
    val userId: UserId,
    val kind: TransactionKind? = null,
) : LedgerQuery<List<CategoryView>>

/** One page of transactions, newest first. */
data class ListTransactionsQuery(
    val userId: UserId,
    val filter: TransactionFilter = TransactionFilter(),
    val limit: Int = 50,
    val offset: Int = 0,
) : LedgerQuery<TransactionPage>
