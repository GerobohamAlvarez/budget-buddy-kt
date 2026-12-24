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

/** With an [accountId], what is saved is the balance of that account, and [savedMinor] does not count. */
@Serializable
data class SavingsGoalRequest(
    val name: String,
    val targetMinor: Long,
    val dueOn: String,
    val savedMinor: Long = 0,
    val accountId: String? = null,
)

/**
 * [savedMinor] is what there is now. [monthlyMinor] is what to save each month to be on time; zero if it is reached
 * or its day has passed. [status]: `in_progress`, `reached` or `overdue`.
 */
@Serializable
data class SavingsGoalDto(
    val id: String,
    val name: String,
    val targetMinor: Long,
    val dueOn: String,
    val savedMinor: Long,
    val percentage: Int,
    val monthlyMinor: Long,
    val status: String,
    val accountId: String? = null,
)
