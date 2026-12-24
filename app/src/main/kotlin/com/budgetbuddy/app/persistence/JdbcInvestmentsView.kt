package com.budgetbuddy.app.persistence

import java.time.LocalDate

import com.budgetbuddy.investments.application.port.FundRecord
import com.budgetbuddy.investments.application.port.InvestmentsView
import com.budgetbuddy.investments.application.port.OrderRecord
import com.budgetbuddy.investments.application.port.PayingAccount
import com.budgetbuddy.investments.events.DatedPrice
import com.budgetbuddy.investments.events.FundChanged
import com.budgetbuddy.investments.events.FundCreated
import com.budgetbuddy.investments.events.FundDetails
import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderCorrected
import com.budgetbuddy.investments.events.OrderDeleted
import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.OrderRecorded
import com.budgetbuddy.investments.events.OrderSide
import com.budgetbuddy.investments.events.PriceDeleted
import com.budgetbuddy.investments.events.PricesLoaded
import com.budgetbuddy.investments.events.UnitPrice
import com.budgetbuddy.investments.events.Units
import com.budgetbuddy.ledger.events.AccountArchived
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountRenamed
import com.budgetbuddy.ledger.events.AccountRestored
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.OpeningBalanceChanged
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

class JdbcInvestmentsView(
    private val database: Database,
) : InvestmentsView {
    override suspend fun apply(event: FundEvent) {
        when (event) {
            is FundCreated -> {
                save(event, event.details)
            }

            is FundChanged -> {
                save(event, event.details)
            }

            is OrderRecorded -> {
                save(event, OrderRecord(event.orderId, event.accountId, event.details))
            }

            is OrderCorrected -> {
                save(event, OrderRecord(event.orderId, event.accountId, event.details))
            }

            is OrderDeleted -> {
                database.execute("DELETE FROM fund_orders WHERE order_id = ?", event.orderId.value)
            }

            is PricesLoaded -> {
                save(event)
            }

            is PriceDeleted -> {
                database.execute(
                    "DELETE FROM fund_prices WHERE fund_id = ? AND date = ?",
                    event.fundId.value,
                    event.date,
                )
            }
        }
    }

    private suspend fun save(
        event: FundEvent,
        details: FundDetails,
    ) {
        database.execute(
            """
            INSERT INTO funds (fund_id, user_id, name, isin, account_id) VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (fund_id) DO UPDATE SET
                name = excluded.name, isin = excluded.isin, account_id = excluded.account_id
            """,
            event.fundId.value,
            event.userId.value,
            details.name,
            details.isin,
            details.accountId.value,
        )
    }

    private suspend fun save(
        event: FundEvent,
        order: OrderRecord,
    ) {
        val details = order.details
        database.execute(
            """
            INSERT INTO fund_orders
                (order_id, user_id, fund_id, account_id, side, date, amount_minor, currency, units, executed_on)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (order_id) DO UPDATE SET side = excluded.side, date = excluded.date,
                amount_minor = excluded.amount_minor, currency = excluded.currency, units = excluded.units,
                executed_on = excluded.executed_on
            """,
            order.orderId.value,
            event.userId.value,
            event.fundId.value,
            order.accountId.value,
            details.side.name,
            details.date,
            details.amount.amountMinor,
            details.amount.currency.name,
            details.units.value,
            details.executedOn,
        )
    }

    /** In one statement: the history of a fund has thousands of prices. */
    private suspend fun save(event: PricesLoaded) {
        database.execute(
            """
            INSERT INTO fund_prices (fund_id, user_id, date, price)
            SELECT ?, ?, * FROM unnest(string_to_array(?, ',')::DATE[], string_to_array(?, ',')::NUMERIC[])
            ON CONFLICT (fund_id, date) DO UPDATE SET price = excluded.price
            """,
            event.fundId.value,
            event.userId.value,
            event.prices.joinToString(",") { it.date.toString() },
            event.prices.joinToString(",") {
                it.price.value.toPlainString()
            },
        )
    }

    override suspend fun clearFunds() {
        database.execute("TRUNCATE funds, fund_orders, fund_prices")
    }

    override suspend fun apply(event: AccountEvent) {
        when (event) {
            is AccountOpened -> {
                database.execute(
                    "INSERT INTO paying_accounts (account_id, user_id, for_investments) VALUES (?, ?, ?)",
                    event.accountId.value,
                    event.userId.value,
                    event.type == AccountType.INVESTMENT,
                )
            }

            is AccountArchived -> {
                setArchived(event.accountId, true)
            }

            is AccountRestored -> {
                setArchived(event.accountId, false)
            }

            is AccountRenamed, is OpeningBalanceChanged -> {}
        }
    }

    private suspend fun setArchived(
        id: AccountId,
        archived: Boolean,
    ) {
        database.execute("UPDATE paying_accounts SET archived = ? WHERE account_id = ?", archived, id.value)
    }

    override suspend fun clearAccounts() {
        database.execute("TRUNCATE paying_accounts")
    }

    override suspend fun account(id: AccountId): PayingAccount? =
        database
            .query(
                "SELECT user_id, for_investments, archived FROM paying_accounts WHERE account_id = ?",
                id.value,
            ) { PayingAccount(UserId(it.getString(1)), it.getBoolean(2), it.getBoolean(3)) }
            .singleOrNull()

    override suspend fun funds(userId: UserId): List<FundRecord> =
        database.query("SELECT * FROM funds WHERE user_id = ? ORDER BY lower(name), fund_id", userId.value) { row ->
            FundRecord(
                FundId(row.getString("fund_id")),
                FundDetails(row.getString("name"), row.getString("isin"), AccountId(row.getString("account_id"))),
            )
        }

    override suspend fun orders(userId: UserId): Map<FundId, List<OrderRecord>> =
        database
            .query("SELECT * FROM fund_orders WHERE user_id = ? ORDER BY number", userId.value) { row ->
                val amount = Money(row.getLong("amount_minor"), Currency.valueOf(row.getString("currency")))
                FundId(row.getString("fund_id")) to
                    OrderRecord(
                        OrderId(row.getString("order_id")),
                        AccountId(row.getString("account_id")),
                        OrderDetails(
                            OrderSide.valueOf(row.getString("side")),
                            row.getObject("date", LocalDate::class.java),
                            amount,
                            Units(row.getBigDecimal("units")),
                            row.getObject("executed_on", LocalDate::class.java),
                        ),
                    )
            }.groupBy({ it.first }, { it.second })

    override suspend fun prices(userId: UserId): Map<FundId, List<DatedPrice>> =
        database
            .query("SELECT fund_id, date, price FROM fund_prices WHERE user_id = ? ORDER BY date", userId.value) {
                FundId(it.getString(1)) to
                    DatedPrice(it.getObject(2, LocalDate::class.java), UnitPrice(it.getBigDecimal(3)))
            }.groupBy({ it.first }, { it.second })
}
