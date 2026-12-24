package com.budgetbuddy.api

import kotlinx.serialization.Serializable

/** Money between two accounts of the user: neither income nor expense. */
@Serializable
data class TransferRequest(
    val fromAccountId: String,
    val toAccountId: String,
    val amountMinor: Long,
    val date: String,
    val description: String = "",
)

/** [frequency]: `weekly`, `monthly` or `yearly`, counted from [startsOn]. */
@Serializable
data class RecurrenceRequest(
    val accountId: String,
    val categoryId: String,
    val amountMinor: Long,
    val description: String,
    val frequency: String,
    val startsOn: String,
    val endsOn: String? = null,
)

/** [nextDate] is null if it has already ended. */
@Serializable
data class RecurrenceDto(
    val id: String,
    val accountId: String,
    val categoryId: String,
    val kind: String,
    val amountMinor: Long,
    val description: String,
    val frequency: String,
    val startsOn: String,
    val endsOn: String?,
    val nextDate: String?,
)

/** An imported transaction whose description contains [text] gets the category. */
@Serializable
data class RuleRequest(
    val text: String,
    val categoryId: String,
)

@Serializable
data class RuleDto(
    val id: String,
    val text: String,
    val categoryId: String,
)

/** How many transactions, already there, a rule would change. */
@Serializable
data class RuleMatchesDto(
    val count: Int,
)

@Serializable
data class BudgetRequest(
    val limitMinor: Long,
)

/** [level]: `on_track`, `warning` (from 80 %) or `exceeded`. */
@Serializable
data class BudgetDto(
    val category: CategoryDto,
    val limitMinor: Long,
    val spentMinor: Long,
    val percentage: Int,
    val level: String,
)
