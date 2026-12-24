package com.budgetbuddy.investments.domain.policy

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

import com.budgetbuddy.investments.domain.entity.FundOrder
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.OrderSide
import com.budgetbuddy.investments.events.UnitPrice

/** What is left of a purchase. */
data class Lot(
    val orderId: OrderId,
    val boughtOn: LocalDate,
    val units: BigDecimal,
    val costMinor: Long,
)

/** The units of a purchase that a sale took. */
data class SoldLot(
    val boughtOn: LocalDate,
    val units: BigDecimal,
    val costMinor: Long,
    val proceedsMinor: Long,
)

data class Sale(
    val orderId: OrderId,
    val soldOn: LocalDate,
    val lots: List<SoldLot>,
) {
    val costMinor: Long get() = lots.sumOf { it.costMinor }
    val proceedsMinor: Long get() = lots.sumOf { it.proceedsMinor }
    val gainMinor: Long get() = proceedsMinor - costMinor
}

/**
 * What a user has of a fund after some orders, with the oldest units sold first (FIFO). The cents of a purchase are
 * shared between what is sold and what is left without losing any.
 */
class Position private constructor(
    val lots: List<Lot>,
    val sales: List<Sale>,
) {
    val units: BigDecimal get() = lots.fold(BigDecimal.ZERO) { sum, lot -> sum + lot.units }
    val costMinor: Long get() = lots.sumOf { it.costMinor }
    val realizedMinor: Long get() = sales.sumOf { it.gainMinor }

    companion object {
        /** Null if some sale has more units than there were that day. On the same day, purchases go first. */
        fun of(orders: List<FundOrder>): Position? {
            val lots = ArrayDeque<Lot>()
            val sales = mutableListOf<Sale>()
            orders.sortedWith(compareBy({ it.details.date }, { it.details.side == OrderSide.SELL })).forEach { order ->
                val details = order.details
                if (details.side == OrderSide.BUY) {
                    lots += Lot(order.orderId, details.date, details.units.value, details.amount.amountMinor)
                } else {
                    sales += Sale(order.orderId, details.date, lots.take(order) ?: return null)
                }
            }
            return Position(lots.toList(), sales)
        }

        private fun ArrayDeque<Lot>.take(sale: FundOrder): List<SoldLot>? {
            var units = sale.details.units.value
            var proceeds = sale.details.amount.amountMinor
            val taken = mutableListOf<SoldLot>()
            while (units.signum() > 0) {
                val lot = removeFirstOrNull() ?: return null
                val used = units.min(lot.units)
                val cost = lot.costMinor.share(used, lot.units)
                val paid = proceeds.share(used, units)
                taken += SoldLot(lot.boughtOn, used, cost, paid)
                if (used < lot.units) addFirst(lot.copy(units = lot.units - used, costMinor = lot.costMinor - cost))
                units -= used
                proceeds -= paid
            }
            return taken
        }

        /** The part of these cents that goes to [part] of [whole]; all of them if it is the whole. */
        private fun Long.share(
            part: BigDecimal,
            whole: BigDecimal,
        ): Long = (toBigDecimal() * part).divide(whole, 0, RoundingMode.HALF_UP).longValueExact()
    }
}

/** What [units] are worth at this price, in cents. */
fun UnitPrice.valueMinor(units: BigDecimal): Long =
    (value * units).movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()
