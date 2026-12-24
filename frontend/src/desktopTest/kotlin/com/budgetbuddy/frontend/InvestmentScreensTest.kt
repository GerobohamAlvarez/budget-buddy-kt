package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.ApiJson
import com.budgetbuddy.api.CreatedDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.FundDto
import com.budgetbuddy.api.FundPriceDto
import com.budgetbuddy.api.FundRequest
import com.budgetbuddy.api.LoadPricesRequest
import com.budgetbuddy.api.LotDto
import com.budgetbuddy.api.OrderDto
import com.budgetbuddy.api.OrderRequest
import com.budgetbuddy.api.PortfolioDto
import com.budgetbuddy.api.PortfolioPointDto
import com.budgetbuddy.api.PriceDto
import com.budgetbuddy.api.PriceRowDto
import com.budgetbuddy.api.PricesPreviewDto
import com.budgetbuddy.api.SaleDto
import com.budgetbuddy.api.SoldLotDto
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionPageDto

@OptIn(ExperimentalTestApi::class)
class InvestmentScreensTest {
    private val accounts =
        listOf(
            AccountDto("bank", "Banco", "bank", 100_000),
            AccountDto("broker", "MyInvestor", "investment", 12_640),
        )
    private val purchase = OrderDto("o1", "buy", "2026-12-03", 30_000, "18.8206", "15.9400")
    private val sale = OrderDto("o2", "sell", "2026-12-10", 12_640, "8.0000", "15.8000")
    private val world =
        FundDto(
            "world",
            "Global Index",
            "IE000ZYRH0Q7",
            "broker",
            "10.8206",
            17_248,
            17_446,
            "16.123",
            "2026-12-22",
            listOf(LotDto("2026-12-03", "10.8206", "15.9400", 17_248, 17_446)),
            listOf(sale, purchase),
            listOf(
                SaleDto(
                    "o2",
                    "2026-12-08",
                    "2026-12-10",
                    listOf(SoldLotDto("2026-12-01", "8", 12_752, 12_640)),
                ),
            ),
        )
    private var portfolio = PortfolioDto(listOf(world), listOf(PortfolioPointDto("2026-12-23", 17_446, 17_248)))

    private fun server(
        location: String,
        vararg more: Pair<String, () -> String>,
    ) = FakeServer(
        location,
        "GET /api/accounts" to { json(accounts) },
        "GET /api/funds" to { json(portfolio) },
        "GET /api/funds/world/prices" to { json(listOf(PriceDto("2026-12-22", "16.123"))) },
        *more,
    )

    private inline fun <reified T> FakeServer.body(route: String): T = ApiJson.decodeFromString(sent(route).last().body)

    private fun ComposeUiTest.text(
        tag: String,
        expected: String,
    ) {
        waitForTag(tag)
        onNodeWithTag(tag).assertTextEquals(expected)
    }

    @Test
    fun `the investments show what the funds are worth and the waiting money`() =
        onComputer {
            setContent { App(server("/investments").platform) }
            text("funds-value", "174,46 €")
            text("funds-gain", "+1,98 € (+1,15 %) sin vender")
            text("waiting-money", "126,40 €")
            waitForText("Con el valor del 22 de diciembre")
            click("tab-funds")
            waitForText("10,8206 participaciones · IE000ZYRH0Q7")
            waitForText("3 de diciembre · 18,8206 part. a 15,9400 €")
            waitForText("−300,00 €")
            waitForText("+126,40 €")
        }

    @Test
    fun `the chart has every day, and is empty before the first order`() =
        onComputer {
            fun day(
                day: Int,
                value: Long,
            ) = PortfolioPointDto("2026-12-${day.toString().padStart(2, '0')}", value, if (value == 0L) 0 else 17_248)
            portfolio = PortfolioDto(listOf(world), List(22) { day(it + 1, if (it < 11) 0 else 17_000L + it) })
            setContent { App(server("/investments").platform) }
            waitForTag("funds-value")
            val chart = onNode(hasContentDescription("Valor de tus fondos", substring = true))
            chart.performMouseInput { moveTo(Offset(width * 0.98f, height / 2f)) }
            waitForText("170,21 €")
            // Where there is nothing it says the nearest day that has something.
            chart.performMouseInput { moveTo(Offset(width * 0.02f, height / 2f)) }
            waitForText("12 de diciembre")
            waitForText("170,11 €")
        }

    @Test
    fun `a fund without a price has no value instead of zero`() =
        onComputer {
            val unpriced =
                world.copy(
                    valueMinor = null,
                    price = null,
                    priceOn = null,
                    lots = world.lots.map { it.copy(valueMinor = null) },
                )
            portfolio = PortfolioDto(listOf(unpriced), listOf(PortfolioPointDto("2026-12-23", 17_248, 17_248)))
            setContent { App(server("/investments").platform) }
            text("funds-value", "Sin valor")
            click("tab-funds")
            click("fund-Global Index")
            text("figure-Valor", "Sin valor")
            text("figure-Ganancia", "—")
        }

    @Test
    fun `without an investment account it asks for one, and with it for a fund`() =
        onComputer {
            portfolio = PortfolioDto(emptyList())
            val server = server("/investments", "POST /api/funds" to { json(CreatedDto("new")) })
            server.answers["GET /api/accounts"] = { json(accounts.take(1)) }
            setContent { App(server.platform) }
            waitForText("Necesitas una cuenta de inversión")
            server.answers["GET /api/accounts"] = { json(accounts) }
            click("go-accounts")
            click("nav-investments")
            click("new-fund")
            waitForTag("fund-name")
            onNodeWithTag("fund-name").performTextInput("Global Index")
            onNodeWithTag("fund-isin").performTextInput("IE00")
            server.failures["POST /api/funds"] = ErrorCodes.INVALID_ISIN
            click("dialog-submit")
            waitForTag("fund-isin-error")
            server.failures.clear()
            onNodeWithTag("fund-isin").performTextReplacement("IE000ZYRH0Q7")
            click("dialog-submit")
            waitForText("Guardado")
            assertEquals(FundRequest("Global Index", "IE000ZYRH0Q7", "broker"), server.body("POST /api/funds"))
        }

    @Test
    fun `an order shows its price before it is saved and warns when it is repeated`() =
        onComputer {
            val route = "POST /api/funds/world/orders"
            val server = server("/investments", route to { json(CreatedDto("new")) })
            setContent { App(server.platform) }
            click("new-order")
            waitForTag("order-amount")
            onNodeWithTag("order-amount").performTextInput("200")
            onNodeWithTag("order-units").performTextInput("12,4200")
            text("order-Precio por participación", "16,1031 €")
            text("order-Dinero en espera después", "−73,60 €")
            onNodeWithTag("missing-money").assertExists()
            server.failures[route] = ErrorCodes.ORDER_REPEATED
            click("dialog-submit")
            waitForText("Guardar igualmente")
            server.failures.clear()
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/funds").size == 2 }
            assertEquals(OrderRequest("buy", "2026-12-23", 20_000, "12.4200", true), server.body(route))
        }

    @Test
    fun `an order is corrected and deleted after asking`() =
        onComputer {
            val route = "/api/funds/world/orders/o2"
            val server = server("/investments", "PUT $route" to { "" }, "DELETE $route" to { "" })
            setContent { App(server.platform) }
            click("tab-funds")
            click("order-o2")
            waitForTag("order-units")
            // Without the sale, the account would have nothing; with this one it has a little more.
            onNodeWithTag("order-amount").performTextReplacement("130")
            text("order-Dinero en espera después", "130,00 €")
            server.failures["PUT $route"] = ErrorCodes.NOT_ENOUGH_UNITS
            click("dialog-submit")
            waitForTag("order-units-error")
            server.failures.clear()
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/funds").size == 2 }
            assertEquals(OrderRequest("sell", "2026-12-10", 13_000, "8.0000"), server.body("PUT $route"))
            click("order-o2")
            click("dialog-delete")
            assertEquals(0, server.sent("DELETE $route").size)
            click("dialog-submit")
            waitForText("Orden borrada")
            assertEquals(1, server.sent("DELETE $route").size)
        }

    @Test
    fun `the page of a fund shows its purchases and corrects its prices`() =
        onComputer {
            val server =
                server(
                    "/investments?fund=world",
                    "POST /api/funds/world/prices" to { "" },
                    "DELETE /api/funds/world/prices/2026-12-22" to { "" },
                )
            setContent { App(server.platform) }
            text("figure-Valor", "174,46 €")
            text("figure-Ganancia", "+1,98 €")
            waitForText("1 compra, 1 venta")
            waitForText("3 dic 2026")
            click("tab-prices")
            waitForTag("correct-2026-12-22")
            onNodeWithTag("correct-2026-12-22").performScrollTo()
            click("correct-2026-12-22")
            waitForTag("price-value")
            onNodeWithTag("price-value").performTextReplacement("16,2")
            click("dialog-submit")
            waitForText("Guardado")
            val saved = server.requests.last { it.body.contains("16.2") }
            assertEquals(PriceDto("2026-12-22", "16.2"), ApiJson.decodeFromString(saved.body))
            onNodeWithTag("back").performScrollTo()
            click("back")
            waitForTag("waiting-money")
            assertEquals("/investments", server.platform.location)
        }

    @Test
    fun `the sales of each year say what they gained`() =
        onComputer {
            val server = server("/investments")
            setContent { App(server.platform) }
            text("year-gain", "−1,12 €")
            waitForText("Ganado en 1 venta")
            click("see-sales")
            text("sales-proceeds", "126,40 €")
            text("sales-cost", "127,52 €")
            text("sales-gain", "−1,12 €")
            waitForText("8 dic 2026")
            waitForText("Abonada el 10 dic 2026")
            waitForText("1 dic 2026")
            click("previous-year")
            waitForText("Sin ventas en 2025")
            assertEquals("/investments?sales=2025", server.platform.location)
        }

    @Test
    fun `an order may say when it was executed`() =
        onComputer {
            val route = "POST /api/funds/world/orders"
            val server = server("/investments", route to { json(CreatedDto("new")) })
            setContent { App(server.platform) }
            click("new-order")
            waitForTag("order-amount")
            onNodeWithTag("order-amount").performTextInput("200")
            onNodeWithTag("order-units").performTextInput("12,42")
            onNodeWithTag("order-executed").performTextInput("30/02/2026")
            click("dialog-submit")
            waitForTag("order-executed-error")
            assertEquals(0, server.sent(route).size)
            onNodeWithTag("order-executed").performTextReplacement("21/12/2026")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent(route).size == 1 }
            val expected = OrderRequest("buy", "2026-12-23", 20_000, "12.42", executedOn = "2026-12-21")
            assertEquals(expected, server.body(route))
        }

    @Test
    fun `prices are reviewed before loading only those that change something`() =
        onComputer {
            val rows =
                listOf(
                    PriceRowDto("repeated", "world", null, "2026-12-22", "16.123"),
                    PriceRowDto("changed", "world", null, "2026-12-21", "15.92", "15.918"),
                    PriceRowDto("new", "world", null, "2026-12-23", "16.2"),
                )
            val server =
                server(
                    "/investments?prices=world",
                    "POST /api/prices/preview" to { json(PricesPreviewDto(listOf("Fecha", "VL"), 0, 1, null, rows)) },
                    "POST /api/prices" to { "" },
                )
            server.platform.file = PickedFile("precios.csv", "eA==")
            setContent { App(server.platform) }
            click("choose-file")
            text("price-counts", "3 filas: 1 nueva, 1 cambia y 1 ya la tienes")
            waitForText("Antes era 15,918 €")
            onNodeWithTag("load").performScrollTo()
            click("load")
            waitForText("2 valores cargados")
            assertEquals(
                LoadPricesRequest(
                    listOf(FundPriceDto("world", "2026-12-21", "15.92"), FundPriceDto("world", "2026-12-23", "16.2")),
                ),
                server.body("POST /api/prices"),
            )
            assertEquals("/investments?fund=world", server.platform.location)
        }

    @Test
    fun `a file with nothing new has nothing to load`() =
        onComputer {
            val rows = listOf(PriceRowDto("repeated", "world", null, "2026-12-22", "16.123"))
            val server =
                server(
                    "/investments?prices=world",
                    "POST /api/prices/preview" to { json(PricesPreviewDto(listOf("Fecha", "VL"), 0, 1, null, rows)) },
                )
            server.platform.file = PickedFile("precios.csv", "eA==")
            setContent { App(server.platform) }
            click("choose-file")
            waitForTag("load")
            onNodeWithTag("load").assertIsNotEnabled()
        }

    @Test
    fun `an order among the transactions leads to the investments`() =
        onComputer {
            val order =
                TransactionDto("o1", "broker", "MyInvestor", null, 30_000, "2026-12-03", "Global Index", "buy")
            val server =
                server(
                    "/transactions",
                    "GET /api/categories" to { "[]" },
                    "GET /api/transactions" to { json(TransactionPageDto(listOf(order), 1, 0, 0)) },
                )
            setContent { App(server.platform) }
            waitForText("Compra · MyInvestor")
            waitForText("−300,00 €")
            click("edit-Global Index")
            waitForTag("waiting-money")
        }

    @Test
    fun `on a phone everything fits in one column`() =
        runComposeUiTest {
            val server = server("/investments")
            setContent { Box(Modifier.size(390.dp, 760.dp)) { App(server.platform) } }
            text("funds-value", "174,46 €")
            onNodeWithTag("fund-Global Index").performScrollTo()
            click("fund-Global Index")
            text("figure-Valor", "174,46 €")
            click("back")
            waitForTag("funds-value")
        }

    @Test
    fun `the money that a purchase lacks is recorded with it, and only once`() =
        onComputer {
            val route = "POST /api/funds/world/orders"
            val server = server("/investments", route to { json(CreatedDto("new")) })
            setContent { App(server.platform) }
            click("new-order")
            waitForTag("order-amount")
            onNodeWithTag("order-source").assertDoesNotExist()
            onNodeWithTag("order-amount").performTextInput("200")
            onNodeWithTag("order-units").performTextInput("12,4200")
            choose("order-source", "bank")
            server.failures["POST /api/transfers"] = ErrorCodes.ACCOUNT_NOT_FOUND
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/transfers").size == 1 }
            waitForIdle()
            server.failures.clear()
            server.answers["POST /api/transfers"] = { json(CreatedDto("move")) }
            server.answers["PUT /api/funds/world/orders/new"] = { "" }
            onNodeWithTag("order-amount").performTextReplacement("210")
            click("dialog-submit")
            waitForText("Guardado")
            assertEquals(1, server.sent(route).size)
            assertEquals(21_000, server.body<OrderRequest>("PUT /api/funds/world/orders/new").amountMinor)
            assertEquals(2, server.sent("POST /api/transfers").size)
        }

    @Test
    fun `the chart of the funds shows the chosen days`() =
        onComputer {
            portfolio =
                PortfolioDto(
                    listOf(world),
                    listOf(
                        PortfolioPointDto("2025-06-01", 10_000, 10_000),
                        PortfolioPointDto("2025-12-31", 12_000, 10_000),
                        PortfolioPointDto("2026-12-23", 17_446, 17_248),
                    ),
                )
            setContent { App(server("/investments").platform) }
            text("funds-value", "174,46 €")
            click("period")
            click("period-previous-year")
            click("period-whole-year")
            text("funds-value", "120,00 €")
            text("funds-gain", "+20,00 € (+20,00 %) sin vender")
            click("period")
            click("period-previous-year")
            click("period-month-1")
            waitForTag("no-funds-then")
            click("period-all")
            text("funds-value", "174,46 €")
        }
}
