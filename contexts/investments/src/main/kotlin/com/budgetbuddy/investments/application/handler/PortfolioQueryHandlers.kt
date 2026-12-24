package com.budgetbuddy.investments.application.handler

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

import com.budgetbuddy.investments.application.port.FundRecord
import com.budgetbuddy.investments.application.port.InvestmentsView
import com.budgetbuddy.investments.application.query.FundPosition
import com.budgetbuddy.investments.application.query.FundSale
import com.budgetbuddy.investments.application.query.GetPortfolioHistoryQuery
import com.budgetbuddy.investments.application.query.GetPortfolioQuery
import com.budgetbuddy.investments.application.query.ListPricesQuery
import com.budgetbuddy.investments.application.query.OpenPurchase
import com.budgetbuddy.investments.application.query.PortfolioMonth
import com.budgetbuddy.investments.application.query.PriceStatus
import com.budgetbuddy.investments.application.query.PricedOrder
import com.budgetbuddy.investments.application.query.ReviewPricesQuery
import com.budgetbuddy.investments.application.query.ReviewedPrice
import com.budgetbuddy.investments.application.query.SoldPart
import com.budgetbuddy.investments.domain.entity.FundOrder
import com.budgetbuddy.investments.domain.policy.Position
import com.budgetbuddy.investments.domain.policy.valueMinor
import com.budgetbuddy.investments.events.DatedPrice
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.UserId

internal suspend fun InvestmentsView.fundOrders(userId: UserId): Map<FundId, List<FundOrder>> =
    orders(userId).mapValues { (_, orders) -> orders.map { FundOrder(it.orderId, it.accountId, it.details) } }

/** The aggregate never records orders that do not add up. */
private fun List<FundOrder>.position() = checkNotNull(Position.of(this)) { "More units were sold than bought" }

/**
 * The orders that had moved money by [day], as the balance of the account does. If a sale was paid before its purchase
 * was charged, those executed by then.
 */
private fun List<FundOrder>.settledBy(day: LocalDate): Position =
    Position.of(filter { it.details.date <= day }) ?: filter { it.taxDate <= day }.position()

/** What was left on [day] and what it was worth with the last price known then, or what it cost if there was none. */
internal fun List<FundOrder>.valuedOn(
    day: LocalDate,
    prices: List<DatedPrice>,
): Pair<Position, Long> {
    val position = settledBy(day)
    val price = prices.lastOrNull { it.date <= day }?.price
    return position to (price?.valueMinor(position.units) ?: position.costMinor)
}

class GetPortfolioHandler(
    private val view: InvestmentsView,
) : QueryHandler<GetPortfolioQuery, List<FundPosition>> {
    override val queryType = GetPortfolioQuery::class

    override suspend fun handle(query: GetPortfolioQuery): List<FundPosition> {
        val orders = view.fundOrders(query.userId)
        val prices = view.prices(query.userId)
        return view.funds(query.userId).map { fund ->
            val own = orders[fund.fundId].orEmpty()
            fund.with(own, prices[fund.fundId]?.lastOrNull())
        }
    }
}

private fun FundRecord.with(
    orders: List<FundOrder>,
    lastPrice: DatedPrice?,
): FundPosition {
    val position = orders.position()
    val byId = orders.associateBy { it.orderId }
    return FundPosition(
        this,
        position.units,
        position.costMinor,
        lastPrice?.price?.valueMinor(position.units),
        lastPrice,
        position.lots.map {
            val price = byId.getValue(it.orderId).unitPrice()
            OpenPurchase(it.boughtOn, it.units, price, it.costMinor, lastPrice?.price?.valueMinor(it.units))
        },
        orders.reversed().sortedByDescending { it.details.date }.map {
            PricedOrder(it.orderId, it.details, it.unitPrice())
        },
        position.sales.map { sale ->
            FundSale(
                sale.orderId,
                sale.soldOn,
                byId.getValue(sale.orderId).details.date,
                sale.lots.map { SoldPart(it.boughtOn, it.units, it.costMinor, it.proceedsMinor) },
            )
        },
    )
}

/** It is only shown, so it does not need all its decimals. */
private fun FundOrder.unitPrice(): BigDecimal =
    BigDecimal
        .valueOf(details.amount.amountMinor, 2)
        .divide(details.units.value, UNIT_PRICE_DECIMALS, RoundingMode.HALF_UP)

private const val UNIT_PRICE_DECIMALS = 4

class ListPricesHandler(
    private val view: InvestmentsView,
) : QueryHandler<ListPricesQuery, List<DatedPrice>> {
    override val queryType = ListPricesQuery::class

    override suspend fun handle(query: ListPricesQuery) = view.prices(query.userId)[query.fundId].orEmpty().reversed()
}

class ReviewPricesHandler(
    private val view: InvestmentsView,
) : QueryHandler<ReviewPricesQuery, List<ReviewedPrice>> {
    override val queryType = ReviewPricesQuery::class

    override suspend fun handle(query: ReviewPricesQuery): List<ReviewedPrice> {
        val known =
            view.prices(query.userId).mapValuesTo(mutableMapOf()) { (_, prices) ->
                prices.associateTo(mutableMapOf()) { it.date to it.price }
            }
        return query.prices.map { (fundId, price) ->
            val previous = known.getOrPut(fundId) { mutableMapOf() }.put(price.date, price.price)
            when {
                previous == null -> ReviewedPrice(PriceStatus.NEW)
                previous.value.compareTo(price.price.value) == 0 -> ReviewedPrice(PriceStatus.REPEATED)
                else -> ReviewedPrice(PriceStatus.CHANGED, previous)
            }
        }
    }
}

class GetPortfolioHistoryHandler(
    private val view: InvestmentsView,
    private val clock: Clock,
) : QueryHandler<GetPortfolioHistoryQuery, List<PortfolioMonth>> {
    override val queryType = GetPortfolioHistoryQuery::class

    override suspend fun handle(query: GetPortfolioHistoryQuery): List<PortfolioMonth> {
        val today = LocalDate.now(clock)
        val orders = view.fundOrders(query.userId)
        val prices = view.prices(query.userId)
        return generateSequence(query.from) { it.plusMonths(1) }
            .takeWhile { it <= minOf(query.until, YearMonth.from(today)) }
            .map { month ->
                val day = minOf(month.atEndOfMonth(), today)
                val funds = orders.map { (fundId, all) -> all.valuedOn(day, prices[fundId].orEmpty()) }
                PortfolioMonth(
                    month,
                    day,
                    funds.sumOf { it.second },
                    funds.sumOf { it.first.costMinor },
                    funds.sumOf { it.first.realizedMinor },
                )
            }.toList()
    }
}
