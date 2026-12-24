package com.budgetbuddy.investments.application.query

import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

import com.budgetbuddy.investments.application.port.FundRecord
import com.budgetbuddy.investments.events.DatedPrice
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.UnitPrice
import com.budgetbuddy.sharedkernel.domain.UserId

/** Every fund of the user, by name. */
data class GetPortfolioQuery(
    val userId: UserId,
) : InvestmentsQuery<List<FundPosition>>

/**
 * What the user has of a fund. The oldest units are sold first (FIFO). [valueMinor] is null without any price: it is
 * unknown, not zero. [orders] has the newest first.
 */
data class FundPosition(
    val fund: FundRecord,
    val units: BigDecimal,
    val costMinor: Long,
    val valueMinor: Long?,
    val lastPrice: DatedPrice?,
    val purchases: List<OpenPurchase>,
    val orders: List<PricedOrder>,
    val sales: List<FundSale>,
)

/** What is left of a purchase. [unitPrice] is what each unit cost. */
data class OpenPurchase(
    val boughtOn: LocalDate,
    val units: BigDecimal,
    val unitPrice: BigDecimal,
    val costMinor: Long,
    val valueMinor: Long?,
)

/** An order with what each unit cost, or was sold for. */
data class PricedOrder(
    val orderId: OrderId,
    val details: OrderDetails,
    val unitPrice: BigDecimal,
)

/** A sale of the day [soldOn], paid on [paidOn], with the purchases its units come from. */
data class FundSale(
    val orderId: OrderId,
    val soldOn: LocalDate,
    val paidOn: LocalDate,
    val parts: List<SoldPart>,
)

data class SoldPart(
    val boughtOn: LocalDate,
    val units: BigDecimal,
    val costMinor: Long,
    val proceedsMinor: Long,
)

/** The prices of a fund, the newest first; empty if it is not of the user. */
data class ListPricesQuery(
    val userId: UserId,
    val fundId: FundId,
) : InvestmentsQuery<List<DatedPrice>>

/** What loading these prices would do, one answer for each. */
data class ReviewPricesQuery(
    val userId: UserId,
    val prices: List<Pair<FundId, DatedPrice>>,
) : InvestmentsQuery<List<ReviewedPrice>>

enum class PriceStatus {
    NEW,
    CHANGED,
    REPEATED,
}

/** [previous] is the one that is there, or the one of an earlier row, if it is different. */
data class ReviewedPrice(
    val status: PriceStatus,
    val previous: UnitPrice? = null,
)

/** The end of each month from [from] to [until]; the current one ends today. */
data class GetPortfolioHistoryQuery(
    val userId: UserId,
    val from: YearMonth,
    val until: YearMonth,
) : InvestmentsQuery<List<PortfolioMonth>>

/**
 * All the funds at the end of a month, with the last price known then. A fund without prices yet is worth what it
 * cost, so buying it does not look like losing the money. [realizedMinor] is what every sale until then gained.
 */
data class PortfolioMonth(
    val month: YearMonth,
    val day: LocalDate,
    val valueMinor: Long,
    val costMinor: Long,
    val realizedMinor: Long,
)
