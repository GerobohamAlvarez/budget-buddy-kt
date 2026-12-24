package com.budgetbuddy.app

import java.time.Clock
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.api.FundRequest
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.api.OrderRequest
import com.budgetbuddy.api.PriceDto

/** Read models can always be recovered from the events. */
class RebuildTest : ApiTest() {
    @Test
    fun `an empty read model is rebuilt at start`() =
        api {
            val ana = signedIn("ana")
            backend.start()
            val before = ana.profile()
            database.execute("TRUNCATE users, projections")
            Backend(backend.config, database, Clock.systemUTC()).start()
            assertEquals(before, ana.profile())
        }

    @Test
    fun `funds, orders and prices come back with all their decimals`() =
        api {
            val ana = signedIn("ana")
            backend.start()
            val broker = ana.openAccount(NewAccountRequest("Broker", "investment", 50_000))
            val fund = ana.createFund(FundRequest("World", "IE000ZYRH0Q7", broker))
            ana.recordOrder(fund, OrderRequest("buy", "2026-01-05", 20_000, "13.054812345678"))
            ana.savePrice(fund, PriceDto("2026-01-06", "16.123456789012"))
            val before = ana.portfolio()
            val balance = ana.accounts()
            database.execute(
                "TRUNCATE funds, fund_orders, fund_prices, paying_accounts, account_orders, account_order_funds, projections",
            )
            Backend(backend.config, database, Clock.systemUTC()).start()
            assertEquals(before, ana.portfolio())
            assertEquals(balance, ana.accounts())
            assertEquals("13.054812345678" to "16.123456789012", before.funds.single().run { units to price })
        }
}
