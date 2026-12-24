package com.budgetbuddy.investments.domain.policy

import java.math.BigDecimal
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

import org.junit.jupiter.api.Test

import com.budgetbuddy.investments.domain.entity.FundOrder
import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.OrderSide
import com.budgetbuddy.investments.events.UnitPrice
import com.budgetbuddy.investments.events.Units
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money

class PositionTest {
    private val account = AccountId()

    private fun order(
        side: OrderSide,
        day: Int,
        minor: Long,
        units: String,
    ) = FundOrder(
        OrderId(),
        account,
        OrderDetails(side, LocalDate.of(2026, 1, day), Money(minor, Currency.EUR), Units(BigDecimal(units))),
    )

    private fun buy(
        day: Int,
        minor: Long,
        units: String,
    ) = order(OrderSide.BUY, day, minor, units)

    private fun sell(
        day: Int,
        minor: Long,
        units: String,
    ) = order(OrderSide.SELL, day, minor, units)

    private fun position(vararg orders: FundOrder) = assertNotNull(Position.of(orders.toList()))

    private fun Position.left() = lots.map { it.units.toPlainString() to it.costMinor }

    @Test
    fun `a partial sale takes the oldest units and their part of the cost`() {
        val position = position(buy(1, 20_000, "13.245"), buy(2, 20_000, "13.0548"), sell(3, 12_640, "8"))
        assertEquals(listOf("5.245" to 7_920L, "13.0548" to 20_000L), position.left())
        assertEquals(27_920, position.costMinor)
        assertEquals("18.2998", position.units.toPlainString())
        assertEquals(12_640L - 12_080L, position.realizedMinor)
    }

    @Test
    fun `a sale across purchases shares its cents without losing any`() {
        val position = position(buy(1, 100, "1"), buy(2, 100, "1"), buy(3, 100, "1"), sell(4, 1_000, "2.5"))
        val sale = position.sales.single()
        assertEquals(listOf(100L, 100L, 50L), sale.lots.map { it.costMinor })
        assertEquals(1_000, sale.proceedsMinor)
        assertEquals(listOf(400L, 400L, 200L), sale.lots.map { it.proceedsMinor })
        assertEquals(listOf("0.5" to 50L), position.left())
        assertEquals(750, sale.gainMinor)
    }

    @Test
    fun `however many sales there are, the whole cost comes out`() {
        val sales = (2..8).map { sell(it, 33, "1") }
        val position = position(buy(1, 100, "7"), *sales.toTypedArray())
        assertEquals(100, position.sales.sumOf { it.costMinor })
        assertEquals(emptyList(), position.lots)
        assertEquals(0, position.costMinor)
        assertEquals(0, position.units.signum())
        assertEquals(131, position.realizedMinor)
    }

    @Test
    fun `the date counts, not the order in which they were recorded`() {
        val late = buy(5, 500, "5")
        val early = buy(1, 100, "5")
        assertEquals(listOf("5" to 500L), position(late, early, sell(6, 200, "5")).left())
        assertNotNull(Position.of(listOf(sell(5, 100, "5"), late)), "on the same day, the purchase goes first")
        assertNull(Position.of(listOf(late, sell(4, 100, "5"))), "there was nothing yet")
        assertNull(Position.of(listOf(early, sell(6, 100, "5.0001"))))
    }

    private fun FundOrder.executedOn(day: Int) = copy(details = details.copy(executedOn = LocalDate.of(2026, 1, day)))

    @Test
    fun `the day they were executed goes before the day of the charge`() {
        val first = buy(9, 100, "1").executedOn(2)
        val second = buy(5, 300, "1")
        val sale = position(second, first, sell(12, 200, "1").executedOn(8)).sales.single()
        assertEquals(listOf(LocalDate.of(2026, 1, 2)), sale.lots.map { it.boughtOn })
        assertEquals(LocalDate.of(2026, 1, 8) to 100L, sale.soldOn to sale.gainMinor)
        assertNull(Position.of(listOf(second, sell(6, 100, "1").executedOn(4))), "there was nothing yet")
    }

    @Test
    fun `nothing was bought`() {
        val position = position()
        assertEquals(listOf(0L, 0L), listOf(position.costMinor, position.realizedMinor))
        assertEquals(0, position.units.signum())
    }

    @Test
    fun `the value keeps every decimal until the end`() =
        assertEquals(80_375, UnitPrice(BigDecimal("16.123")).valueMinor(BigDecimal("49.8511")))
}
