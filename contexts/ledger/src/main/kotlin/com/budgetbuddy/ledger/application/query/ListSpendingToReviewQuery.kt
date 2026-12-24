package com.budgetbuddy.ledger.application.query

import java.time.LocalDate

import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.sharedkernel.domain.UserId

/** The expenses of the last year that are worth a look. */
data class ListSpendingToReviewQuery(
    val userId: UserId,
) : LedgerQuery<SpendingReview>

/** [items] with those that cost more in a year first. [repeatedMonthlyMinor] is what repeats every month. */
data class SpendingReview(
    val items: List<SpendingToReview>,
    val repeatedMonthlyMinor: Long,
)

/**
 * @property description the one of the last expense, as the bank wrote it.
 * @property previousMinor what it cost before, only if its price went up.
 * @property yearlyMinor what it costs in a year; for a possible duplicate, what would be recovered.
 */
data class SpendingToReview(
    val reason: ReviewReason,
    val description: String,
    val category: CategoryView?,
    val amountMinor: Long,
    val previousMinor: Long?,
    val times: Int,
    val lastOn: LocalDate,
    val yearlyMinor: Long,
)

enum class ReviewReason {
    /** About the same amount once a month: a subscription, a bill or a fee of a school. */
    REPEATED,

    /** It repeats, and its price went up. */
    PRICE_RISE,

    /** What a bank charges. */
    FEE,

    /** The same amount in the same place, the same day or the next one. */
    DUPLICATED,
}
