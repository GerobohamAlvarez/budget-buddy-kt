package com.budgetbuddy.ledger.application.port

import java.time.LocalDate
import java.time.YearMonth

import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.UserId

/** Amounts of the views are in the minor unit of the user's base currency, the only one of the ledger. */
data class AccountView(
    val accountId: AccountId,
    val name: String,
    val type: AccountType,
    val balanceMinor: Long,
)

data class CategoryView(
    val categoryId: CategoryId,
    val name: String,
    val kind: TransactionKind,
    val color: String,
)

data class TransactionView(
    val transactionId: TransactionId,
    val account: AccountRef,
    val category: CategoryView,
    val amountMinor: Long,
    val date: LocalDate,
    val description: String,
)

data class AccountRef(
    val accountId: AccountId,
    val name: String,
)

/** Which transactions to list; a null field does not filter. [text] looks in the description. */
data class TransactionFilter(
    val month: YearMonth? = null,
    val accountId: AccountId? = null,
    val categoryId: CategoryId? = null,
    val kind: TransactionKind? = null,
    val text: String? = null,
)

/** [total], [incomeMinor] and [expenseMinor] add up every page. */
data class TransactionPage(
    val items: List<TransactionView>,
    val total: Int,
    val incomeMinor: Long,
    val expenseMinor: Long,
)

/**
 * Read model of the ledger: accounts, categories and transactions of each user. The `apply` functions
 * keep it up to date; the others never return data of another user.
 */
interface LedgerView {
    suspend fun apply(event: AccountEvent)

    suspend fun apply(event: CategoryEvent)

    suspend fun apply(event: TransactionEvent)

    suspend fun clearAccounts()

    suspend fun clearCategories()

    suspend fun clearTransactions()

    /** By name. */
    suspend fun accounts(userId: UserId): List<AccountView>

    /** By name; expenses and incomes, or only those of [kind]. */
    suspend fun categories(
        userId: UserId,
        kind: TransactionKind? = null,
    ): List<CategoryView>

    /** Newest first. */
    suspend fun transactions(
        userId: UserId,
        filter: TransactionFilter,
        limit: Int,
        offset: Int,
    ): TransactionPage
}
