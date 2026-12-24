package com.budgetbuddy.app.http

import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

import io.ktor.http.HttpStatusCode
import org.junit.jupiter.api.Test

import com.budgetbuddy.api.BudgetBuddyClient
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.FundPriceDto
import com.budgetbuddy.api.FundRequest
import com.budgetbuddy.api.LoadPricesRequest
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.api.OrderRequest
import com.budgetbuddy.api.PriceDto
import com.budgetbuddy.api.PricesFileRequest
import com.budgetbuddy.api.SaleDto
import com.budgetbuddy.api.SoldLotDto
import com.budgetbuddy.api.TransactionFilterDto
import com.budgetbuddy.app.ApiTest

/** Funds, their orders and their prices. */
class InvestmentApiTest : ApiTest() {
    private val today = LocalDate.now(ZoneOffset.UTC)
    private val yesterday = today.minusDays(1).toString()
    private val invalid = HttpStatusCode.UnprocessableEntity
    private val missing = HttpStatusCode.NotFound
    private val conflict = HttpStatusCode.Conflict
    private val isin = "IE000ZYRH0Q7"

    private inner class Investor(
        val user: BudgetBuddyClient,
        val broker: String,
        val fund: String,
    ) {
        suspend fun waiting() = user.accounts().single { it.id == broker }.balanceMinor

        suspend fun fund() = user.portfolio().funds.single()
    }

    private suspend fun BudgetBuddyClient.investor(): Investor {
        val broker = openAccount(NewAccountRequest("Broker", "investment", 50_000))
        return Investor(this, broker, createFund(FundRequest("World", isin, broker)))
    }

    private fun buy(
        minor: Long = 20_000,
        units: String = "13.2450",
        date: String = yesterday,
    ) = OrderRequest("buy", date, minor, units)

    @Test
    fun `everything needs a session`() =
        api {
            assertPrivate(
                "GET /funds",
                "POST /funds",
                "PUT /funds/x",
                "POST /funds/x/orders",
                "PUT /funds/x/orders/y",
                "DELETE /funds/x/orders/y",
                "GET /funds/x/prices",
                "POST /funds/x/prices",
                "DELETE /funds/x/prices/2026-01-01",
                "POST /prices/preview",
                "POST /prices",
            )
        }

    @Test
    fun `an order moves the money that waits, and is neither an expense nor an income`() =
        api {
            val ana = signedIn("ana").investor()
            val id = ana.user.recordOrder(ana.fund, buy())
            assertEquals(30_000, ana.waiting())
            ana.user.recordOrder(ana.fund, OrderRequest("sell", today.toString(), 12_640, "8"))
            assertEquals(42_640, ana.waiting())
            val page = ana.user.transactions(TransactionFilterDto(accountId = ana.broker))
            assertEquals(listOf("sell", "buy"), page.items.map { it.kind })
            assertEquals(listOf("World", "World"), page.items.map { it.description })
            assertEquals(listOf(0L, 0L), listOf(page.incomeMinor, page.expenseMinor))
            assertTrue(page.days.all { it.netMinor == 0L })
            assertEquals(
                0,
                ana.user
                    .monthlySummary()
                    .current.expenseMinor,
            )
            ana.user.correctOrder(ana.fund, id, buy(minor = 21_000))
            assertEquals(41_640, ana.waiting())
            assertError(conflict, ErrorCodes.NOT_ENOUGH_UNITS) { ana.user.deleteOrder(ana.fund, id) }
            val sale = ana.fund().orders.first()
            assertEquals(listOf("sell", "8", "15.8000"), listOf(sale.side, sale.units, sale.price))
            ana.user.deleteOrder(ana.fund, sale.id)
            ana.user.deleteOrder(ana.fund, id)
            assertEquals(50_000, ana.waiting())
            assertEquals(0, ana.user.transactions().total)
        }

    @Test
    fun `a fund shows what is left of each purchase and its value with the last price`() =
        api {
            val ana = signedIn("ana").investor()
            ana.user.recordOrder(ana.fund, buy())
            ana.user.recordOrder(ana.fund, buy(minor = 30_000, units = "18.8206", date = today.toString()))
            ana.user.recordOrder(ana.fund, OrderRequest("sell", today.toString(), 12_640, "8"))
            val unpriced = ana.fund()
            assertNull(unpriced.valueMinor)
            assertEquals("24.0656" to 37_920L, unpriced.units to unpriced.costMinor)
            assertEquals(
                listOf("5.245" to 7_920L, "18.8206" to 30_000L),
                unpriced.lots.map { it.units to it.costMinor },
            )
            assertEquals(
                37_920,
                ana.user
                    .portfolio()
                    .history
                    .last()
                    .valueMinor,
                "without a price, what it cost",
            )
            ana.user.savePrice(ana.fund, PriceDto(yesterday, "16.123"))
            val fund = ana.fund()
            assertEquals(listOf<Any?>(38_801L, "16.123", yesterday), fund.run { listOf(valueMinor, price, priceOn) })
            assertEquals(
                38_801,
                ana.user
                    .portfolio()
                    .history
                    .last()
                    .valueMinor,
            )
            ana.user.savePrice(ana.fund, PriceDto(yesterday, "16"))
            assertEquals(listOf(PriceDto(yesterday, "16")), ana.user.prices(ana.fund))
            ana.user.deletePrice(ana.fund, yesterday)
            assertError(missing, ErrorCodes.NOT_FOUND) { ana.user.deletePrice(ana.fund, yesterday) }
        }

    @Test
    fun `a sale says what it gained with the purchases it comes from`() =
        api {
            val ana = signedIn("ana").investor()
            val before = today.minusDays(9).toString()
            ana.user.recordOrder(ana.fund, buy(minor = 1_000, units = "1").copy(executedOn = before))
            ana.user.recordOrder(ana.fund, buy(minor = 2_000, units = "1"))
            val sold = OrderRequest("sell", today.toString(), 4_500, "1.5", executedOn = yesterday)
            val id = ana.user.recordOrder(ana.fund, sold)
            val lots = listOf(SoldLotDto(before, "1", 1_000, 3_000), SoldLotDto(yesterday, "0.5", 1_000, 1_500))
            assertEquals(listOf(SaleDto(id, yesterday, today.toString(), lots)), ana.fund().sales)
            assertEquals(listOf(yesterday, null, before), ana.fund().orders.map { it.executedOn })
            assertError(invalid, ErrorCodes.EXECUTED_AFTER_SETTLED) {
                ana.user.correctOrder(ana.fund, id, sold.copy(date = yesterday, executedOn = today.toString()))
            }
        }

    @Test
    fun `the net worth has the funds, and buying does not change it`() =
        api {
            val ana = signedIn("ana").investor()
            val before = ana.user.evolution().last()
            assertEquals(listOf(50_000L, null, null), before.run { listOf(netWorthMinor, fundsMinor, fundsCostMinor) })
            ana.user.recordOrder(ana.fund, buy(units = "10", date = today.toString()))
            val bought = ana.user.evolution().last()
            assertEquals(listOf(50_000L, 20_000L), bought.run { listOf(netWorthMinor, fundsMinor) })
            ana.user.savePrice(ana.fund, PriceDto(today.toString(), "21"))
            val priced = ana.user.evolution().last()
            assertEquals(
                listOf(51_000L, 21_000L, 20_000L),
                priced.run { listOf(netWorthMinor, fundsMinor, fundsCostMinor) },
            )
            assertEquals(listOf(0L, 0L), priced.run { listOf(incomeMinor, expenseMinor) })
        }

    @Test
    fun `nobody touches the funds of another user`() =
        api {
            val ana = signedIn("ana").investor()
            val order = ana.user.recordOrder(ana.fund, buy())
            val eva = signedIn("eva")
            assertEquals(emptyList(), eva.portfolio().funds)
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.changeFund(ana.fund, FundRequest("X", isin, ana.broker)) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.recordOrder(ana.fund, buy()) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.correctOrder(ana.fund, order, buy()) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.deleteOrder(ana.fund, order) }
            assertError(missing, ErrorCodes.NOT_FOUND) { eva.savePrice(ana.fund, PriceDto(yesterday, "1")) }
            assertEquals(emptyList(), eva.prices(ana.fund))
            assertError(invalid, ErrorCodes.ACCOUNT_NOT_FOUND) { eva.createFund(FundRequest("X", isin, ana.broker)) }
            eva.investor()
        }

    @Test
    fun `every problem has its code`() =
        api {
            val ana = signedIn("ana").investor()
            val user = ana.user
            val bank = user.openAccount(NewAccountRequest("Bank", "bank"))
            assertError(conflict, ErrorCodes.ISIN_TAKEN) { user.createFund(FundRequest("X", isin, ana.broker)) }
            assertError(invalid, ErrorCodes.INVALID_ISIN) { user.createFund(FundRequest("X", "ES", ana.broker)) }
            assertError(
                invalid,
                ErrorCodes.INVALID_NAME,
            ) { user.createFund(FundRequest("", "US0378331005", ana.broker)) }
            assertError(
                invalid,
                ErrorCodes.ACCOUNT_NOT_FOUND,
            ) { user.createFund(FundRequest("X", "US0378331005", bank)) }
            user.recordOrder(ana.fund, buy())
            assertError(conflict, ErrorCodes.ORDER_REPEATED) { user.recordOrder(ana.fund, buy()) }
            user.recordOrder(ana.fund, buy().copy(evenIfRepeated = true))
            assertError(invalid, ErrorCodes.INVALID_AMOUNT) { user.recordOrder(ana.fund, buy(minor = 0)) }
            assertError(invalid, ErrorCodes.INVALID_UNITS) { user.recordOrder(ana.fund, buy(units = "0")) }
            assertError(HttpStatusCode.BadRequest, ErrorCodes.INVALID_REQUEST) {
                user.recordOrder(ana.fund, buy(units = "1,5"))
            }
            val future = today.plusDays(2).toString()
            assertError(invalid, ErrorCodes.FUTURE_DATE) { user.recordOrder(ana.fund, buy(date = future)) }
            assertError(invalid, ErrorCodes.INVALID_PRICE) { user.savePrice(ana.fund, PriceDto(yesterday, "0")) }
        }

    @Test
    fun `a file of prices is reviewed, and loading it twice changes nothing`() =
        api {
            val ana = signedIn("ana").investor()
            val day = today.minusDays(3)
            ana.user.savePrice(ana.fund, PriceDto(day.toString(), "15.918"))
            ana.user.savePrice(ana.fund, PriceDto(day.minusDays(1).toString(), "15.9"))
            val csv =
                "Fecha;ISIN;VL\n$yesterday;$isin;16,123\n$day;;15,981\n${day.minusDays(1)};$isin;15,900\n" +
                    "$day;US0378331005;3,5\n$day;$isin;-\n"
            val content = Base64.getEncoder().encodeToString(csv.toByteArray())
            val preview = ana.user.previewPrices(PricesFileRequest(content, ana.fund))
            assertEquals(
                listOf("new", "changed", "repeated", "unknown_fund", "unreadable"),
                preview.rows.map { it.status },
            )
            assertEquals("15.918", preview.rows[1].previous)
            val withoutFund = ana.user.previewPrices(PricesFileRequest(content))
            assertEquals("unknown_fund", withoutFund.rows[1].status)
            val rows =
                preview.rows.filter { it.status == "new" || it.status == "changed" }.map {
                    FundPriceDto(it.fundId!!, it.date!!, it.price!!)
                }
            ana.user.loadPrices(LoadPricesRequest(rows))
            ana.user.loadPrices(LoadPricesRequest(rows))
            assertEquals(listOf("16.123", "15.981", "15.9"), ana.user.prices(ana.fund).map { it.price })
            val again =
                ana.user
                    .previewPrices(PricesFileRequest(content, ana.fund))
                    .rows
                    .take(3)
            assertTrue(again.all { it.status == "repeated" })
            assertError(invalid, ErrorCodes.UNREADABLE_FILE) { ana.user.previewPrices(PricesFileRequest("aGVsbG8=")) }
        }
}
