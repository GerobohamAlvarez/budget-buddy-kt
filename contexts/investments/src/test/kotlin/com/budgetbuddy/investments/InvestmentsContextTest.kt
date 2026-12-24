package com.budgetbuddy.investments

import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.assertEquals
import kotlin.test.assertNull

import org.junit.jupiter.api.Test

import com.budgetbuddy.investments.application.command.ChangeFundCommand
import com.budgetbuddy.investments.application.command.CorrectOrderCommand
import com.budgetbuddy.investments.application.command.CreateFundCommand
import com.budgetbuddy.investments.application.command.DeleteOrderCommand
import com.budgetbuddy.investments.application.command.DeletePriceCommand
import com.budgetbuddy.investments.application.command.InvestmentsCommand
import com.budgetbuddy.investments.application.command.LoadPricesCommand
import com.budgetbuddy.investments.application.command.RecordOrderCommand
import com.budgetbuddy.investments.application.query.FundPosition
import com.budgetbuddy.investments.application.query.GetDailyPortfolioQuery
import com.budgetbuddy.investments.application.query.GetPortfolioHistoryQuery
import com.budgetbuddy.investments.application.query.GetPortfolioQuery
import com.budgetbuddy.investments.application.query.InvestmentsQuery
import com.budgetbuddy.investments.application.query.ListPricesQuery
import com.budgetbuddy.investments.application.query.PriceStatus
import com.budgetbuddy.investments.application.query.ReviewPricesQuery
import com.budgetbuddy.investments.domain.aggregate.FundError
import com.budgetbuddy.investments.events.DatedPrice
import com.budgetbuddy.investments.events.FundDetails
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.OrderSide
import com.budgetbuddy.investments.events.UnitPrice
import com.budgetbuddy.investments.events.Units
import com.budgetbuddy.investments.module.InvestmentsModule
import com.budgetbuddy.ledger.events.AccountArchived
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountRestored
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.ContextTest

/** Tests of the whole investments context: the real module on in-memory infrastructure. */
class InvestmentsContextTest :
    ContextTest<InvestmentsModule>(
        commands = InvestmentsCommand::class,
        queries = InvestmentsQuery::class,
        module = { infra -> InvestmentsModule(infra.eventStore, infra.clock, InMemoryInvestmentsView()) },
    ) {
    private val ana = UserId("ana")
    private val eva = UserId("eva")
    private val broker = AccountId("broker")
    private val bank = AccountId("bank")
    private val world = FundId("world")
    private val today = LocalDate.now(infra.clock)
    private val details = FundDetails("World", "IE000ZYRH0Q7", broker)

    private suspend fun setUp() {
        val zero = Money(0, Currency.EUR)
        infra.eventBus.publish(
            listOf(
                AccountOpened(broker, ana, "Broker", AccountType.INVESTMENT, zero, today),
                AccountOpened(bank, ana, "Bank", AccountType.BANK, zero, today),
                AccountOpened(AccountId("eva"), eva, "Broker", AccountType.INVESTMENT, zero, today),
            ),
        )
        assertSuccess(dispatch(create()))
    }

    private fun create(
        id: FundId = world,
        of: FundDetails = details,
        userId: UserId = ana,
    ) = CreateFundCommand(id, userId, of, Currency.EUR)

    private fun order(
        side: OrderSide,
        daysAgo: Long,
        minor: Long,
        units: String,
    ) = OrderDetails(side, today.minusDays(daysAgo), Money(minor, Currency.EUR), Units(BigDecimal(units)))

    private suspend fun record(
        order: OrderDetails,
        id: OrderId = OrderId(),
        evenIfRepeated: Boolean = false,
    ) = dispatch(RecordOrderCommand(id, world, ana, order, evenIfRepeated))

    private fun price(
        daysAgo: Long,
        value: String,
    ) = DatedPrice(today.minusDays(daysAgo), UnitPrice(BigDecimal(value)))

    private suspend fun load(vararg prices: DatedPrice) =
        dispatch(LoadPricesCommand(ana, mapOf(world to prices.toList())))

    private suspend fun position() = ask(GetPortfolioQuery(ana)).single()

    private fun FundPosition.realizedMinor() = sales.flatMap { it.parts }.sumOf { it.proceedsMinor - it.costMinor }

    @Test
    fun `a fund needs a valid ISIN, that is not repeated, and an investment account of the user`() =
        test {
            setUp()
            val other = FundId()
            assertFailure(FundError.AlreadyExists, dispatch(create()))
            assertFailure(FundError.IsinTaken, dispatch(create(other, details.copy(isin = "ie000zyrh0q7"))))
            assertFailure(FundError.InvalidIsin, dispatch(create(other, details.copy(isin = "IE000ZYRH0Q8"))))
            val apple = details.copy(isin = "US0378331005")
            assertFailure(FundError.InvalidName, dispatch(create(other, apple.copy(name = " "))))
            listOf(bank, AccountId("eva"), AccountId("none")).forEach {
                assertFailure(FundError.AccountNotFound, dispatch(create(other, apple.copy(accountId = it))))
            }
            val inDollars = create(other, apple).copy(currency = Currency.USD)
            assertFailure(FundError.NotInEuros, dispatch(inDollars))
            assertSuccess(dispatch(create(other, details.copy(accountId = AccountId("eva")), eva)))
            assertFailure(FundError.NotFound, dispatch(ChangeFundCommand(world, eva, details)))
            assertSuccess(dispatch(ChangeFundCommand(world, ana, apple.copy(name = " Apple "))))
            assertEquals(apple.copy(name = "Apple"), position().fund.details)
        }

    @Test
    fun `an archived account takes no orders nor loses those it paid`() =
        test {
            setUp()
            val bought = OrderId()
            assertSuccess(record(order(OrderSide.BUY, 3, 10_000, "10"), bought))
            infra.eventBus.publish(listOf(AccountArchived(broker, ana)))
            assertFailure(FundError.AccountArchived, record(order(OrderSide.BUY, 1, 1, "1")))
            assertFailure(FundError.AccountArchived, dispatch(DeleteOrderCommand(bought, world, ana)))
            assertSuccess(dispatch(ChangeFundCommand(world, ana, details.copy(name = "Other"))))
            infra.eventBus.publish(listOf(AccountRestored(broker, ana)))
            assertSuccess(dispatch(DeleteOrderCommand(bought, world, ana)))
        }

    @Test
    fun `nobody sells more than there was that day, not even after correcting an order`() =
        test {
            setUp()
            val bought = OrderId()
            val sold = OrderId()
            assertSuccess(record(order(OrderSide.BUY, 10, 10_000, "10"), bought))
            assertFailure(FundError.NotEnoughUnits, record(order(OrderSide.SELL, 11, 1_000, "1")))
            assertFailure(FundError.NotEnoughUnits, record(order(OrderSide.SELL, 5, 1_000, "10.0001")))
            assertSuccess(record(order(OrderSide.SELL, 5, 5_000, "4"), sold))
            assertFailure(FundError.NotEnoughUnits, dispatch(DeleteOrderCommand(bought, world, ana)))
            val corrections = listOf(order(OrderSide.BUY, 4, 10_000, "10"), order(OrderSide.BUY, 10, 10_000, "3"))
            corrections.forEach {
                assertFailure(FundError.NotEnoughUnits, dispatch(CorrectOrderCommand(bought, world, ana, it)))
            }
            assertSuccess(dispatch(CorrectOrderCommand(bought, world, ana, order(OrderSide.BUY, 10, 20_000, "8"))))
            assertEquals(10_000, position().costMinor)
            assertEquals(-5_000, position().realizedMinor())
            assertSuccess(dispatch(DeleteOrderCommand(sold, world, ana)))
            assertSuccess(dispatch(DeleteOrderCommand(bought, world, ana)))
            assertFailure(FundError.OrderNotFound, dispatch(DeleteOrderCommand(bought, world, ana)))
            assertEquals(emptyList(), position().orders)
        }

    @Test
    fun `an order just like another one needs the user to insist`() =
        test {
            setUp()
            assertSuccess(record(order(OrderSide.BUY, 1, 10_000, "10")))
            val same = order(OrderSide.BUY, 1, 10_000, "10.000")
            assertFailure(FundError.OrderRepeated, record(same))
            assertSuccess(record(same, evenIfRepeated = true))
            assertEquals(2, position().orders.size)
        }

    @Test
    fun `an order may say when it was executed, never after its charge`() =
        test {
            setUp()
            val bought = order(OrderSide.BUY, 1, 10_000, "10")
            val late = bought.copy(executedOn = today)
            assertFailure(FundError.ExecutedAfterSettled, record(late))
            assertSuccess(record(bought.copy(executedOn = today.minusDays(4))))
            assertFailure(FundError.OrderRepeated, record(bought))
            // The sale is paid before the purchase is charged, but it was executed later.
            val sale = order(OrderSide.SELL, 2, 6_000, "5").copy(executedOn = today.minusDays(3))
            assertSuccess(record(sale))
            val position = position()
            assertEquals(today.minusDays(3), position.sales.single().soldOn)
            assertEquals(today.minusDays(4), position.purchases.single().boughtOn)
            assertEquals(today.minusDays(2), position.sales.single().paidOn)
            assertEquals(1_000, position.realizedMinor())
            val month = YearMonth.from(today)
            assertEquals(5_000, ask(GetPortfolioHistoryQuery(ana, month, month)).single().costMinor)
        }

    @Test
    fun `orders need sound values and belong to one user`() =
        test {
            setUp()
            assertFailure(FundError.InvalidAmount, record(order(OrderSide.BUY, 1, 0, "1")))
            listOf("0", "-1", "0.0000000000001", "1000000001").forEach {
                assertFailure(FundError.InvalidUnits, record(order(OrderSide.BUY, 1, 1, it)))
            }
            assertFailure(FundError.FutureDate, record(order(OrderSide.BUY, -1, 1, "1")))
            val buy = order(OrderSide.BUY, 1, 100, "1")
            assertFailure(FundError.NotFound, dispatch(RecordOrderCommand(OrderId(), world, eva, buy)))
            val id = OrderId()
            assertSuccess(record(buy, id))
            assertFailure(FundError.NotFound, dispatch(CorrectOrderCommand(id, world, eva, buy)))
            assertFailure(FundError.NotFound, dispatch(DeleteOrderCommand(id, world, eva)))
            assertFailure(FundError.OrderNotFound, dispatch(CorrectOrderCommand(OrderId(), world, ana, buy)))
            assertEquals(emptyList(), ask(GetPortfolioQuery(eva)))
        }

    @Test
    fun `a fund without prices has no value, and then it has that of the last one`() =
        test {
            setUp()
            assertSuccess(record(order(OrderSide.BUY, 9, 77_920, "49.8511")))
            assertNull(position().valueMinor)
            assertSuccess(load(price(3, "15.981"), price(1, "16.123"), price(5, "17")))
            assertEquals(80_375, position().valueMinor)
            val purchase = position().purchases.single()
            assertEquals(80_375L to BigDecimal("15.6305"), purchase.valueMinor to purchase.unitPrice)
            assertEquals(BigDecimal("15.6305"), position().orders.single().unitPrice)
            assertSuccess(dispatch(DeletePriceCommand(world, ana, today.minusDays(1))))
            assertEquals(price(3, "15.981"), position().lastPrice)
            assertFailure(FundError.PriceNotFound, dispatch(DeletePriceCommand(world, ana, today)))
            assertFailure(FundError.NotFound, dispatch(DeletePriceCommand(world, eva, today.minusDays(3))))
        }

    @Test
    fun `loading the same prices again changes nothing`() =
        test {
            setUp()
            val loaded = listOf(price(2, "15.90"), price(1, "16"))
            assertSuccess(load(*loaded.toTypedArray()))
            val rows = listOf(price(2, "15.9"), price(1, "16.1"), price(0, "17"), price(0, "17.0")).map { world to it }
            val reviewed = ask(ReviewPricesQuery(ana, rows))
            assertEquals(
                listOf(PriceStatus.REPEATED, PriceStatus.CHANGED, PriceStatus.NEW, PriceStatus.REPEATED),
                reviewed.map { it.status },
            )
            assertEquals(BigDecimal("16"), reviewed[1].previous?.value)
            assertSuccess(load(*loaded.toTypedArray()))
            assertEquals(2, ask(ListPricesQuery(ana, world)).size)
            assertEquals(emptyList(), ask(ListPricesQuery(eva, world)))
            assertFailure(FundError.InvalidPrice, load(price(4, "15"), price(1, "0")))
            assertFailure(FundError.FutureDate, load(price(-1, "15")))
            assertFailure(FundError.NotFound, dispatch(LoadPricesCommand(eva, mapOf(world to loaded))))
            assertEquals(2, ask(ListPricesQuery(ana, world)).size)
        }

    @Test
    fun `each day has the last price known, from the start of the month of the first order`() =
        test {
            setUp()
            assertEquals(emptyList(), ask(GetDailyPortfolioQuery(ana)))
            val first = YearMonth.from(today).minusMonths(1).atDay(10)

            fun ago(day: LocalDate) = today.toEpochDay() - day.toEpochDay()
            assertSuccess(record(order(OrderSide.BUY, ago(first), 10_000, "10")))
            assertSuccess(load(price(ago(first.plusDays(2)), "11"), price(ago(first.plusDays(5)), "9")))
            val days = ask(GetDailyPortfolioQuery(ana))
            assertEquals(first.withDayOfMonth(1), days.first().day)
            assertEquals(today, days.last().day)
            assertEquals(ago(days.first().day) + 1, days.size.toLong())
            assertEquals(
                listOf(0L, 10_000L, 10_000L, 11_000L, 11_000L, 11_000L, 9_000L, 9_000L),
                days.filter { it.day in first.minusDays(1)..first.plusDays(6) }.map { it.valueMinor },
            )
            assertEquals(listOf(0L, 10_000L), days.map { it.costMinor }.distinct())
            assertSuccess(record(order(OrderSide.BUY, ago(first.minusYears(3)), 10_000, "10")))
            val year = ask(GetDailyPortfolioQuery(ana))
            assertEquals(YearMonth.from(today).minusMonths(11).atDay(1), year.first().day)
        }

    @Test
    fun `each month ends with the last price known then`() =
        test {
            setUp()
            val month = YearMonth.from(today)
            val before = month.minusMonths(1)

            fun ago(day: LocalDate) = today.toEpochDay() - day.toEpochDay()
            assertSuccess(record(order(OrderSide.BUY, ago(before.minusMonths(1).atDay(5)), 10_000, "10")))
            assertSuccess(load(price(ago(before.atDay(3)), "11")))
            assertSuccess(record(order(OrderSide.SELL, 0, 6_000, "5")))
            val history = ask(GetPortfolioHistoryQuery(ana, before.minusMonths(2), month.plusMonths(3)))
            assertEquals((3L downTo 0).map { month.minusMonths(it) }, history.map { it.month })
            assertEquals(listOf(0L, 10_000L, 11_000L, 5_500L), history.map { it.valueMinor })
            assertEquals(listOf(0L, 10_000L, 10_000L, 5_000L), history.map { it.costMinor })
            assertEquals(listOf(0L, 0L, 0L, 1_000L), history.map { it.realizedMinor })
            assertEquals(today, history.last().day)
        }
}
