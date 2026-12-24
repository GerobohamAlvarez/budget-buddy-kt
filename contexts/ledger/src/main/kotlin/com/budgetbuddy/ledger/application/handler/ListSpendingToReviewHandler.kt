package com.budgetbuddy.ledger.application.handler

import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.MovementFilter
import com.budgetbuddy.ledger.application.port.MovementKind
import com.budgetbuddy.ledger.application.port.MovementView
import com.budgetbuddy.ledger.application.query.ListSpendingToReviewQuery
import com.budgetbuddy.ledger.application.query.ReviewReason
import com.budgetbuddy.ledger.application.query.SpendingReview
import com.budgetbuddy.ledger.application.query.SpendingToReview
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.sharedkernel.application.QueryHandler

/** Handles [ListSpendingToReviewQuery]. The expenses of a place are those whose descriptions say the same. */
class ListSpendingToReviewHandler(
    private val view: LedgerView,
    private val clock: Clock,
) : QueryHandler<ListSpendingToReviewQuery, SpendingReview> {
    override val queryType = ListSpendingToReviewQuery::class

    override suspend fun handle(query: ListSpendingToReviewQuery): SpendingReview {
        val today = LocalDate.now(clock)
        val filter =
            MovementFilter(
                kind = MovementKind.EXPENSE,
                status = TransactionStatus.PAID,
                from = today.minusYears(1).plusDays(1),
                to = today,
            )
        val places =
            view
                .movements(query.userId, filter, Int.MAX_VALUE, 0)
                .items
                .filter { !it.isPart }
                .groupBy { placeOf(it.description) }
                .filterKeys { it.isNotEmpty() }
                .values
                .map { expenses -> expenses.sortedBy { it.date } }
        val (fees, others) = places.partition { FEE.containsMatchIn(it.last().description.lowercase()) }
        val repeated = others.mapNotNull { repeated(it, today) }
        val found = fees.map(::fee) + repeated + others.flatMap { duplicated(it, today) }
        return SpendingReview(found.sortedByDescending { it.yearlyMinor }, repeated.sumOf { it.amountMinor })
    }

    private fun fee(expenses: List<MovementView>) =
        expenses.last().toReview(ReviewReason.FEE, expenses.size, expenses.sumOf { it.amountMinor })

    /** Once in each of the last months, up to now, for about the same. */
    private fun repeated(
        expenses: List<MovementView>,
        today: LocalDate,
    ): SpendingToReview? {
        val byMonth = expenses.groupBy { YearMonth.from(it.date) }
        val last = YearMonth.from(expenses.last().date)
        if (ChronoUnit.DAYS.between(expenses.last().date, today) > MAX_DAYS_AGO) return null
        val run =
            generateSequence(last) { it.minusMonths(1) }
                .map { byMonth[it]?.singleOrNull() }
                .takeWhile { it != null }
                .filterNotNull()
                .toList()
        if (run.size < LEAST_MONTHS) return null
        val recent = run.take(LEAST_MONTHS).map { it.amountMinor }
        if (recent.max() * 2 > recent.min() * 3) return null
        val now = run.first()
        val before = run.priceBefore()
        val reason = if (before == null) ReviewReason.REPEATED else ReviewReason.PRICE_RISE
        return now.toReview(reason, run.size, now.amountMinor * MONTHS, before)
    }

    /** What it cost, if it was always the same and then always more. A bill that changes every month has no price. */
    private fun List<MovementView>.priceBefore(): Long? {
        val now = first().amountMinor
        val earlier = dropWhile { it.amountMinor == now }.map { it.amountMinor }
        val before = earlier.firstOrNull() ?: return null
        val isPrice = earlier.size >= 2 && earlier.all { it == before }
        return before.takeIf { isPrice && now - before >= LEAST_RISE }
    }

    private fun duplicated(
        expenses: List<MovementView>,
        today: LocalDate,
    ): List<SpendingToReview> =
        expenses
            .filter { it.amountMinor >= LEAST_DUPLICATED && it.date > today.minusDays(DUPLICATED_DAYS) }
            .groupBy { it.amountMinor }
            .values
            .flatMap { same ->
                same.zipWithNext().filter { (one, other) -> other.date <= one.date.plusDays(1) }.map { (_, other) ->
                    other.toReview(ReviewReason.DUPLICATED, 2, other.amountMinor)
                }
            }

    private fun MovementView.toReview(
        reason: ReviewReason,
        times: Int,
        yearlyMinor: Long,
        previousMinor: Long? = null,
    ) = SpendingToReview(reason, description, category, amountMinor, previousMinor, times, date, yearlyMinor)

    /** The words that do not change from one expense to the next: without numbers, months nor how it was paid. */
    private fun placeOf(description: String): String =
        description
            .lowercase()
            .split(NOT_WORD)
            .filter { word -> word.isNotEmpty() && word.none(Char::isDigit) && word !in USUAL }
            .joinToString(" ")

    private companion object {
        const val MONTHS = 12
        const val LEAST_MONTHS = 3
        const val MAX_DAYS_AGO = 40L
        const val LEAST_RISE = 50L
        const val LEAST_DUPLICATED = 100L
        const val DUPLICATED_DAYS = 90L
        val NOT_WORD = Regex("""[^\p{L}\p{N}]+""")
        val FEE = Regex("""\b(comisi[oó]n(es)?|commissions?|fees?|descubierto|overdraft)\b""")
        val USUAL =
            (
                "compra pago recibo adeudo tarjeta tarj bizum sepa purchase payment card direct debit " +
                    "enero febrero marzo abril mayo junio julio agosto septiembre octubre noviembre diciembre " +
                    "january february march april may june july august september october november december"
            ).split(' ').toSet()
    }
}
