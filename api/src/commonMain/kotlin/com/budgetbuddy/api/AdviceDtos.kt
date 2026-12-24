package com.budgetbuddy.api

import kotlinx.serialization.Serializable

/**
 * What the user says about their life; null is not said. Assistants see it only if [shared].
 *
 * @property housing `rent`, `mortgage`, `owned` or `with_others`.
 * @property work `permanent`, `temporary`, `self_employed`, `student`, `unemployed` or `retired`.
 * @property debtInterest hundredths of a percent: 325 is 3.25 %.
 * @property cushionMonths months of expenses the user wants to have put by.
 */
@Serializable
data class AboutUserDto(
    val people: Int? = null,
    val dependents: Int? = null,
    val housing: String? = null,
    val work: String? = null,
    val debtMinor: Long? = null,
    val debtMonthlyMinor: Long? = null,
    val debtInterest: Int? = null,
    val cushionMonths: Int? = null,
    val note: String = "",
    val shared: Boolean = false,
)

/**
 * A usual month, on average, of those from [from] to [to].
 *
 * @property repeatedMonthlyMinor what repeats every month for about the same amount.
 * @property availableMinor what there is in the accounts, without those of investments.
 * @property cushionTenths tenths of a month that it would last; null if nothing is spent.
 */
@Serializable
data class FinancialOverviewDto(
    val from: String,
    val to: String,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val repeatedMonthlyMinor: Long,
    val availableMinor: Long,
    val investedMinor: Long,
    val cushionTenths: Int?,
    val dearest: MonthAmountsDto,
    val spending: List<CategorySpendingDto>,
)

/** [overview] is null without any transaction. */
@Serializable
data class FinancialOverviewResponse(
    val overview: FinancialOverviewDto?,
)

/**
 * An expense that is worth a look.
 *
 * @property reason `repeated`, `price_rise`, `fee` or `duplicated`.
 * @property previousMinor what it cost before, only if its price went up.
 * @property yearlyMinor what it costs in a year; for a possible duplicate, what would be recovered.
 */
@Serializable
data class SpendingToReviewDto(
    val reason: String,
    val description: String,
    val category: CategoryDto?,
    val amountMinor: Long,
    val previousMinor: Long?,
    val times: Int,
    val lastOn: String,
    val yearlyMinor: Long,
)

@Serializable
data class SpendingReviewDto(
    val items: List<SpendingToReviewDto>,
    val repeatedMonthlyMinor: Long,
)

/**
 * What an assistant wants to change, that waits for the user.
 *
 * @property details the arguments of [tool], with the names of accounts and categories instead of their ids.
 * @property movements those it would change, as they are now.
 */
@Serializable
data class ProposalDto(
    val id: String,
    val tokenName: String,
    val tool: String,
    val proposedAt: String,
    val details: List<ProposalDetailDto>,
    val movements: List<TransactionDto>,
)

/** [name] ends in `Minor` if [value] is an amount. */
@Serializable
data class ProposalDetailDto(
    val name: String,
    val value: String,
)
