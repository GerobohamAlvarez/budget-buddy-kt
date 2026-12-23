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
)

@Serializable
data class NewAccountRequest(
    val name: String,
    val type: String,
    val openingBalanceMinor: Long = 0,
)

@Serializable
data class NameRequest(
    val name: String,
)

@Serializable
data class ColorRequest(
    val color: String,
)

/** [kind]: `expense` or `income`. [color]: `#RRGGBB`. */
@Serializable
data class CategoryDto(
    val id: String,
    val name: String,
    val kind: String,
    val color: String,
)

@Serializable
data class NewCategoryRequest(
    val name: String,
    val kind: String,
    val color: String,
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

@Serializable
data class TransactionDto(
    val id: String,
    val accountId: String,
    val accountName: String,
    val category: CategoryDto,
    val amountMinor: Long,
    val date: String,
    val description: String,
)

/** [total], [incomeMinor] and [expenseMinor] add up the transactions of every page. */
@Serializable
data class TransactionPageDto(
    val items: List<TransactionDto>,
    val total: Int,
    val incomeMinor: Long,
    val expenseMinor: Long,
)

/** A null field does not filter. [month] is `yyyy-MM`; [text] looks in the description. */
data class TransactionFilterDto(
    val month: String? = null,
    val accountId: String? = null,
    val categoryId: String? = null,
    val kind: String? = null,
    val text: String? = null,
)
