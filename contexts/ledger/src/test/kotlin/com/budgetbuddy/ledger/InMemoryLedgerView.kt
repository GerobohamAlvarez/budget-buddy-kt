package com.budgetbuddy.ledger

import java.time.YearMonth

import com.budgetbuddy.ledger.application.port.AccountRef
import com.budgetbuddy.ledger.application.port.AccountView
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.TransactionFilter
import com.budgetbuddy.ledger.application.port.TransactionPage
import com.budgetbuddy.ledger.application.port.TransactionView
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountRenamed
import com.budgetbuddy.ledger.events.CategoryColorChanged
import com.budgetbuddy.ledger.events.CategoryCreated
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.CategoryRenamed
import com.budgetbuddy.ledger.events.TransactionDeleted
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.ledger.events.TransactionUpdated
import com.budgetbuddy.sharedkernel.domain.UserId

/** [LedgerView] in memory, to test the context without a database. */
class InMemoryLedgerView : LedgerView {
    private val accounts = mutableMapOf<AccountId, Pair<UserId, AccountView>>()
    private val categories = mutableMapOf<CategoryId, Pair<UserId, CategoryView>>()
    private val transactions = mutableMapOf<TransactionId, Pair<UserId, TransactionDetails>>()

    override suspend fun apply(event: AccountEvent) {
        when (event) {
            is AccountOpened -> {
                accounts[event.accountId] =
                    event.userId to
                    AccountView(event.accountId, event.name, event.type, event.openingBalance.amountMinor)
            }

            is AccountRenamed -> {
                accounts.computeIfPresent(event.accountId) { _, (user, view) -> user to view.copy(name = event.name) }
            }
        }
    }

    override suspend fun apply(event: CategoryEvent) {
        when (event) {
            is CategoryCreated -> {
                categories[event.categoryId] =
                    event.userId to CategoryView(event.categoryId, event.name, event.kind, event.color.hex)
            }

            is CategoryRenamed -> {
                change(event.categoryId) { it.copy(name = event.name) }
            }

            is CategoryColorChanged -> {
                change(event.categoryId) { it.copy(color = event.color.hex) }
            }
        }
    }

    private fun change(
        id: CategoryId,
        change: (CategoryView) -> CategoryView,
    ) {
        categories.computeIfPresent(id) { _, (user, view) -> user to change(view) }
    }

    override suspend fun apply(event: TransactionEvent) {
        when (event) {
            is TransactionRecorded -> transactions[event.transactionId] = event.userId to event.details
            is TransactionUpdated -> transactions[event.transactionId] = event.userId to event.details
            is TransactionDeleted -> transactions -= event.transactionId
        }
    }

    override suspend fun clearAccounts() = accounts.clear()

    override suspend fun clearCategories() = categories.clear()

    override suspend fun clearTransactions() = transactions.clear()

    override suspend fun accounts(userId: UserId): List<AccountView> =
        accounts.values.of(userId).sortedBy { it.name.lowercase() }.map { account ->
            val moved =
                transactions.values
                    .of(
                        userId,
                    ).filter { it.accountId == account.accountId }
                    .sumOf { it.signed() }
            account.copy(balanceMinor = account.balanceMinor + moved)
        }

    override suspend fun categories(
        userId: UserId,
        kind: TransactionKind?,
    ): List<CategoryView> =
        categories.values
            .of(userId)
            .filter { kind == null || it.kind == kind }
            .sortedBy { it.name.lowercase() }

    override suspend fun transactions(
        userId: UserId,
        filter: TransactionFilter,
        limit: Int,
        offset: Int,
    ): TransactionPage {
        val found =
            transactions.entries
                .reversed()
                .filter { (_, value) -> value.first == userId && filter.accepts(value.second) }
                .sortedByDescending { it.value.second.date }
                .map { (id, value) -> view(id, value.second) }
        return TransactionPage(
            found.drop(offset).take(limit),
            found.size,
            found.filter { it.category.kind == TransactionKind.INCOME }.sumOf { it.amountMinor },
            found.filter { it.category.kind == TransactionKind.EXPENSE }.sumOf { it.amountMinor },
        )
    }

    private fun view(
        id: TransactionId,
        details: TransactionDetails,
    ) = TransactionView(
        id,
        AccountRef(details.accountId, accounts.getValue(details.accountId).second.name),
        categories.getValue(details.categoryId).second,
        details.amount.amountMinor,
        details.date,
        details.description,
    )

    private fun TransactionFilter.accepts(details: TransactionDetails) =
        (month == null || month == YearMonth.from(details.date)) &&
            (accountId == null || accountId == details.accountId) &&
            (categoryId == null || categoryId == details.categoryId) &&
            (kind == null || kind == details.kind) &&
            (text == null || details.description.contains(text, ignoreCase = true))

    private fun TransactionDetails.signed() =
        if (kind == TransactionKind.INCOME) amount.amountMinor else -amount.amountMinor

    private fun <T> Collection<Pair<UserId, T>>.of(userId: UserId) = filter { it.first == userId }.map { it.second }
}
