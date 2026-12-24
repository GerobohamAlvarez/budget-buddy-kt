package com.budgetbuddy.ledger.application.port

import java.time.LocalDate
import java.time.YearMonth

import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.CategoryIcon
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.StatementLine
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionOrigin
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.ledger.events.TransferEvent
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.UserId

/** Amounts of the views are in the minor unit of the user's base currency, the only one of the ledger. */
data class AccountView(
    val accountId: AccountId,
    val name: String,
    val type: AccountType,
    val balanceMinor: Long,
    val archived: Boolean = false,
    val openingBalanceMinor: Long = 0,
)

data class CategoryView(
    val categoryId: CategoryId,
    val name: String,
    val kind: TransactionKind,
    val color: String,
    val icon: CategoryIcon = CategoryIcon.OTHER,
)

data class AccountRef(
    val accountId: AccountId,
    val name: String,
)

enum class MovementKind {
    EXPENSE,
    INCOME,
    TRANSFER,

    /** An order of a fund, that takes money out of the account or brings it back: neither an expense nor an income. */
    BUY,
    SELL,
}

/** A transaction, a transfer, that has [transferTo], or an order of a fund; only the first has a category. */
data class MovementView(
    val id: String,
    val kind: MovementKind,
    val account: AccountRef,
    val transferTo: AccountRef?,
    val category: CategoryView?,
    val amountMinor: Long,
    val date: LocalDate,
    val description: String,
    val status: TransactionStatus = TransactionStatus.PAID,
    val origin: TransactionOrigin = TransactionOrigin.MANUAL,
    /** It is a part of a purchase divided between categories. */
    val isPart: Boolean = false,
)

/** Which movements to list; a null field does not filter. [text] looks in the description. */
data class MovementFilter(
    val month: YearMonth? = null,
    val accountId: AccountId? = null,
    val categoryId: CategoryId? = null,
    val kind: MovementKind? = null,
    val text: String? = null,
    val origin: TransactionOrigin? = null,
    val status: TransactionStatus? = null,
    /** First day, included. */
    val from: LocalDate? = null,
    /** Last day, included. */
    val to: LocalDate? = null,
)

/** What the paid transactions of a day add up to, negative if more was spent. Only expenses and incomes count. */
data class DayTotal(
    val date: LocalDate,
    val netMinor: Long,
)

/**
 * [total], [incomeMinor] and [expenseMinor] add up every page; the amounts, without the pending ones.
 * [days] has the days of [items], each one with all it has, even if part of it is in another page.
 */
data class MovementPage(
    val items: List<MovementView>,
    val total: Int,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val days: List<DayTotal> = emptyList(),
)

/** A movement as another one is compared with it to find duplicates: [signedMinor] is negative if it subtracts. */
data class MovementKey(
    val date: LocalDate,
    val signedMinor: Long,
)

/**
 * Read model of accounts, categories and movements of each user. The `apply` functions keep it up to
 * date; the others never return data of another user.
 */
interface LedgerView {
    suspend fun apply(event: AccountEvent)

    suspend fun apply(event: CategoryEvent)

    suspend fun apply(event: TransactionEvent)

    suspend fun apply(event: TransferEvent)

    suspend fun apply(event: FundEvent)

    suspend fun clearAccounts()

    suspend fun clearCategories()

    suspend fun clearTransactions()

    suspend fun clearTransfers()

    suspend fun clearOrders()

    /** By name, the archived ones last. */
    suspend fun accounts(userId: UserId): List<AccountView>

    /** By name; expenses and incomes, or only those of [kind]. */
    suspend fun categories(
        userId: UserId,
        kind: TransactionKind? = null,
    ): List<CategoryView>

    /** How many transactions, pending included, each category has; those without any are left out. */
    suspend fun transactionCounts(userId: UserId): Map<CategoryId, Int>

    /** Newest first. */
    suspend fun movements(
        userId: UserId,
        filter: MovementFilter,
        limit: Int,
        offset: Int,
    ): MovementPage

    suspend fun transaction(
        userId: UserId,
        id: TransactionId,
    ): MovementView?

    suspend fun transfer(
        userId: UserId,
        id: TransferId,
    ): MovementView?

    /** Every transaction, pending included, of [categoryId]. */
    suspend fun transactionsOf(
        userId: UserId,
        categoryId: CategoryId,
    ): List<TransactionId>

    /**
     * The lines of the statements of the account that were imported, even if their movements were deleted. The
     * line of a converted movement counts once.
     */
    suspend fun statementLines(
        accountId: AccountId,
        from: LocalDate,
        to: LocalDate,
    ): List<StatementLine>

    /**
     * What the account has between two dates, both included, that did not come from a line of its statements; pending
     * ones too. The parts of a purchase count as one, as in the statement of the bank.
     */
    suspend fun keysOf(
        accountId: AccountId,
        from: LocalDate,
        to: LocalDate,
    ): List<MovementKey>
}
