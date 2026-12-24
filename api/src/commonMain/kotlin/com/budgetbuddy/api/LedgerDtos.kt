package com.budgetbuddy.api

import kotlinx.serialization.Serializable

/** Id of what a request has just created. */
@Serializable
data class CreatedDto(
    val id: String,
)

/** [type]: `bank`, `cash`, `card`, `savings` or `investment`. Amounts are in cents of the base currency. */
@Serializable
data class AccountDto(
    val id: String,
    val name: String,
    val type: String,
    val balanceMinor: Long,
    /** It no longer takes part in new transactions. */
    val archived: Boolean = false,
    /** What it had before its first transaction. */
    val openingBalanceMinor: Long = 0,
)

@Serializable
data class NewAccountRequest(
    val name: String,
    val type: String,
    val openingBalanceMinor: Long = 0,
)

@Serializable
data class OpeningBalanceRequest(
    val openingBalanceMinor: Long,
)

@Serializable
data class NameRequest(
    val name: String,
)

@Serializable
data class ColorRequest(
    val color: String,
)

@Serializable
data class IconRequest(
    val icon: String,
)

/**
 * [kind]: `expense` or `income`. [color]: `#RRGGBB`. [icon]: `food`, `home`, `leisure`, `clothes`, `transport`,
 * `health`, `work`, `sport`, `energy`, `screen`, `travel`, `gift`, `education`, `car`, `refund` or `other`.
 * [transactionCount] only comes in the list of categories.
 */
@Serializable
data class CategoryDto(
    val id: String,
    val name: String,
    val kind: String,
    val color: String,
    val transactionCount: Int = 0,
    val icon: String = "other",
)

@Serializable
data class NewCategoryRequest(
    val name: String,
    val kind: String,
    val color: String,
    val icon: String = "other",
)

/** Several transactions, all expenses or all incomes, that change to a category. */
@Serializable
data class ReassignRequest(
    val transactionIds: List<String>,
    val categoryId: String,
)

/** A purchase divided between categories of one kind: a transaction for each of its [parts], two or more. */
@Serializable
data class SplitRequest(
    val accountId: String,
    val date: String,
    val description: String = "",
    val parts: List<SplitPartDto>,
)

@Serializable
data class SplitPartDto(
    val categoryId: String,
    val amountMinor: Long,
)

/** The transactions of the parts, in order. */
@Serializable
data class SplitDto(
    val ids: List<String>,
)

/** [date] is `yyyy-MM-dd`. [amountMinor] is always positive: the kind of the category gives its sign. */
@Serializable
data class TransactionRequest(
    val accountId: String,
    val categoryId: String,
    val amountMinor: Long,
    val date: String,
    val description: String = "",
)

/**
 * A transaction, or a transfer: a transfer has no [category] and goes to [toAccountId].
 *
 * @property kind `expense`, `income` or `transfer`.
 * @property status `paid` or `pending`; a pending one does not count yet in balances and reports.
 * @property origin `manual`, `recurring` or `imported`.
 */
@Serializable
data class TransactionDto(
    val id: String,
    val accountId: String,
    val accountName: String,
    val category: CategoryDto?,
    val amountMinor: Long,
    val date: String,
    val description: String,
    val kind: String,
    val toAccountId: String? = null,
    val toAccountName: String? = null,
    val status: String = "paid",
    val origin: String = "manual",
    /** A part of a purchase divided between categories. */
    val isPart: Boolean = false,
)

/** What the paid transactions of a day add up to, negative if more was spent. Transfers do not count. */
@Serializable
data class DayTotalDto(
    val date: String,
    val netMinor: Long,
)

/**
 * [total], [incomeMinor] and [expenseMinor] add up every page; the amounts, only what is paid.
 * [days] has the days of [items], each one with all it has, even if part of it is in another page.
 */
@Serializable
data class TransactionPageDto(
    val items: List<TransactionDto>,
    val total: Int,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val days: List<DayTotalDto> = emptyList(),
)

/** A null field does not filter. [month] is `yyyy-MM`; [text] looks in the description. */
data class TransactionFilterDto(
    val month: String? = null,
    val accountId: String? = null,
    val categoryId: String? = null,
    val kind: String? = null,
    val text: String? = null,
    val status: String? = null,
    val origin: String? = null,
    val from: String? = null,
    val to: String? = null,
)
