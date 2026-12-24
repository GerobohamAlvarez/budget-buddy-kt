package com.budgetbuddy.app.mcp

import java.time.LocalDate
import java.time.YearMonth

import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.app.http.parseDate
import com.budgetbuddy.app.http.parseMonth
import com.budgetbuddy.app.http.unprocessable
import com.budgetbuddy.identity.application.query.GetProfileQuery
import com.budgetbuddy.ledger.application.port.AccountView
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.query.ListAccountsQuery
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.Currency

// Arguments that several tools share. People talk about names, so those work as well as ids.

internal fun McpRequest.month(): YearMonth = text("month")?.let(::parseMonth) ?: YearMonth.now(backend.clock)

internal suspend fun McpRequest.baseCurrency(): Currency =
    checkNotNull(backend.queryBus.ask(GetProfileQuery(userId))) { "The user has no profile" }.preferences.baseCurrency

/** The date of the argument [name], or null if it is missing. */
internal fun McpRequest.date(name: String): LocalDate? = text(name)?.let(::parseDate)

internal suspend fun McpRequest.accountNamed(nameOrId: String): AccountView {
    val accounts = backend.queryBus.ask(ListAccountsQuery(userId))
    return accounts.firstOrNull { it.accountId.value == nameOrId }
        ?: accounts.filter { it.name.equals(nameOrId.trim(), ignoreCase = true) }.minByOrNull { it.archived }
        ?: throw unprocessable(ErrorCodes.ACCOUNT_NOT_FOUND, "There is no account called $nameOrId")
}

internal suspend fun McpRequest.categoryNamed(
    nameOrId: String,
    kind: TransactionKind? = null,
): CategoryView =
    backend.queryBus
        .ask(ListCategoriesQuery(userId, kind))
        .firstOrNull { it.categoryId.value == nameOrId || it.name.equals(nameOrId.trim(), ignoreCase = true) }
        ?: throw unprocessable(ErrorCodes.CATEGORY_NOT_FOUND, "There is no category of that kind called $nameOrId")
