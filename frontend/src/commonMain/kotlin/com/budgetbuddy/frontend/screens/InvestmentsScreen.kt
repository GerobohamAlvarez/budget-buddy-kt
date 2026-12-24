package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.FundDto
import com.budgetbuddy.api.OrderDto
import com.budgetbuddy.api.PortfolioDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Period
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.AreaChart
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.ChartTip
import com.budgetbuddy.frontend.ui.Chevron
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.GlyphIcon
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.LegendLine
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalBack
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.NewButton
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.PageTabs
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PeriodButton
import com.budgetbuddy.frontend.ui.PeriodPills
import com.budgetbuddy.frontend.ui.PeriodSwitch
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.RowAction
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SideBySide
import com.budgetbuddy.frontend.ui.TipLine
import com.budgetbuddy.frontend.ui.actsAs

/** The accounts, of any kind, and the funds that some of them pay for. */
class InvestmentsData(
    val portfolio: PortfolioDto,
    val accounts: List<AccountDto>,
) {
    val funds: List<FundDto> get() = portfolio.funds
    val payingAccounts: List<AccountDto> get() = accounts.filter { it.type == INVESTMENT && !it.archived }

    fun accountOf(fund: FundDto): AccountDto? = accounts.firstOrNull { it.id == fund.accountId }
}

internal const val INVESTMENT = "investment"
private const val FUND = "?fund="
private const val PRICES = "?prices="
private const val SALES = "?sales="
private const val SHOWN_ORDERS = 10
private const val GENERAL = "general"
private const val FUNDS = "funds"

/** The page of one fund. */
fun fundPath(id: String): String = Page.INVESTMENTS.path + FUND + id

/** The page that loads prices from a file, with [fundId] already chosen. */
fun pricesPath(fundId: String = ""): String = Page.INVESTMENTS.path + PRICES + fundId

/** The page with the sales of [year]. */
fun salesPath(year: Int): String = Page.INVESTMENTS.path + SALES + year

/** The funds of the user, the orders they already placed and what they are worth. */
@Composable
fun InvestmentsScreen(state: AppState) {
    var version by remember { mutableIntStateOf(0) }
    val location = state.location
    Loaded(
        state,
        version,
        load = {
            coroutineScope {
                val portfolio = async { state.api.portfolio() }
                val accounts = async { state.api.accounts() }
                InvestmentsData(portfolio.await(), accounts.await())
            }
        },
    ) { data ->
        val fund = data.funds.firstOrNull { it.id == location.substringAfter(FUND, "") }
        when {
            fund != null -> {
                FundScreen(state, fund, data) { version++ }
            }

            SALES in location -> {
                val year = location.substringAfter(SALES).toIntOrNull() ?: state.today.take(4).toInt()
                SalesScreen(state, data.funds, year)
            }

            PRICES in location -> {
                PricesScreen(state, data.funds, location.substringAfter(PRICES))
            }

            else -> {
                Investments(state, data) { version++ }
            }
        }
    }
}

/** A page inside the investments, with the way back to them. */
@Composable
fun InvestmentsSubpage(
    state: AppState,
    title: String,
    subtitle: String,
    tabs: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val back = { state.goTo(Page.INVESTMENTS.path) }
    CompositionLocalProvider(LocalBack provides back) { PageHeader(title, subtitle, tabs, actions = actions) }
}

@Composable
private fun Investments(
    state: AppState,
    data: InvestmentsData,
    onChange: () -> Unit,
) {
    val texts = LocalTexts.current
    var ordering by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf<OrderDto?>(null) }

    fun close(changed: Boolean) {
        ordering = false
        creating = false
        edited = null
        if (changed) onChange()
    }
    val tabs: @Composable () -> Unit = {
        PageTabs(state, Page.INVESTMENTS, listOf(GENERAL to texts.tabGeneral, FUNDS to texts.tabFunds))
    }
    PageHeader(texts.investments, texts.investmentsSubtitle, tabs.takeIf { data.funds.isNotEmpty() }) {
        if (data.funds.isNotEmpty()) {
            if (!LocalNarrow.current) {
                SecondaryButton(texts.loadPrices, { state.goTo(pricesPath()) }, Modifier.testTag("load-prices"))
            }
            NewButton(texts.newOrder, texts.newOrderShort, "new-order") { ordering = true }
        }
    }
    when {
        data.funds.isNotEmpty() -> {
            val phone = LocalNarrow.current
            val general: @Composable () -> Unit = {
                SideBySide(
                    2.55f to { ValuePanel(state, data, it) },
                    1f to { modifier ->
                        Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            val rest = if (phone) Modifier else Modifier.weight(1f)
                            WaitingPanel(state, data, rest)
                            if (data.funds.any { it.sales.isNotEmpty() }) SalesPanel(state, data.funds, rest)
                        }
                    },
                    fills = true,
                )
            }
            when {
                phone -> {
                    general()
                    FundsPanel(state, data.funds, Modifier) { creating = true }
                    OrdersPanel(state, data.funds, Modifier) { edited = it }
                }

                state.tabs[Page.INVESTMENTS] == FUNDS -> {
                    SideBySide(
                        1f to { FundsPanel(state, data.funds, it) { creating = true } },
                        1f to { OrdersPanel(state, data.funds, it) { order -> edited = order } },
                        fills = true,
                    )
                }

                else -> {
                    general()
                }
            }
        }

        state.preferences.baseCurrency != "EUR" -> {
            Panel { EmptyState(texts.noFunds, texts.errorNotInEuros) }
        }

        data.payingAccounts.isEmpty() -> {
            Panel {
                EmptyState(texts.needInvestmentAccount, texts.needInvestmentAccountNote) {
                    LinkButton(texts.goToAccounts, { state.open(Page.ACCOUNTS) }, "go-accounts")
                }
            }
        }

        else -> {
            Panel {
                EmptyState(texts.noFunds, texts.noFundsNote) {
                    PrimaryButton(texts.newFund, { creating = true }, Modifier.testTag("new-fund"))
                }
            }
        }
    }
    if (creating) FundDialog(state, null, data, ::close)
    if (ordering) OrderDialog(state, null, data.funds.first(), data, ::close)
    edited?.let { order ->
        OrderDialog(state, order, data.funds.first { order in it.orders }, data, ::close)
    }
}

/** What the funds were worth each day against what they cost. */
@Composable
private fun ValuePanel(
    state: AppState,
    data: InvestmentsData,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    val period = state.fundsPeriod
    val from = period.from(state.today).orEmpty()
    val history = data.portfolio.history.filter { it.day >= from && it.day <= period.to(state.today) }
    val phone = LocalNarrow.current
    val periods: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PeriodPills(state, period, { state.fundsPeriod = it })
            PeriodButton(state, period, { state.fundsPeriod = it }, onlyIcon = true)
        }
    }
    val held = data.funds.filter { it.costMinor > 0 }
    val unpriced = held.count { it.valueMinor == null }
    Panel(modifier, texts.fundsValue, {
        if (!phone &&
            data.portfolio.history.isNotEmpty()
        ) {
            periods()
        }
    }, spacing = 8.dp) {
        if (phone && data.portfolio.history.isNotEmpty()) {
            PeriodSwitch(state, period, { state.fundsPeriod = it }, pillsInside = true)
        }
        val shown = history.lastOrNull()
        if (shown == null && data.portfolio.history.isNotEmpty()) {
            Muted(texts.noFundsThen, Modifier.testTag("no-funds-then"))
            return@Panel
        }
        if (shown == null || (held.isNotEmpty() && unpriced == held.size)) {
            Heading(texts.noValue, Modifier.testTag("funds-value"), size = 34.sp)
            Muted(if (held.isEmpty()) texts.noOrdersNote else texts.noValueNote)
            return@Panel
        }
        Column {
            Heading(
                formats.money(shown.valueMinor),
                Modifier.testTag("funds-value"),
                size = if (LocalNarrow.current) 38.sp else 46.sp,
            )
            GainText(shown.valueMinor - shown.costMinor, shown.costMinor, Modifier.testTag("funds-gain"))
        }
        val pricedOn = held.mapNotNull { it.priceOn }.minOrNull()
        when {
            // They are about today.
            shown != data.portfolio.history.last() -> Muted(formats.day(shown.day, state.today))

            unpriced > 0 -> Muted(texts.countedAtCost(unpriced))

            pricedOn != null -> Muted(texts.withPriceOf(texts.inSentence(formats.day(pricedOn, state.today))))
        }
        // Before the first order there is nothing to draw: as zeros, they would flatten all the rest.
        val days = history.dropWhile { it.valueMinor == 0L && it.costMinor == 0L }.ifEmpty { history }
        // Somebody who hears it does not want every day.
        val told = days.filterIndexed { index, it -> index == days.lastIndex || days[index + 1].day.endsWith("-01") }
        AreaChart(
            days.map { it.valueMinor },
            palette.positive,
            "${texts.fundsValue}: " +
                told.joinToString { "${formats.day(it.day, state.today)} ${formats.money(it.valueMinor)}" },
            Modifier
                .padding(top = 8.dp)
                .then(if (LocalNarrow.current) Modifier.height(200.dp) else Modifier.weight(1f)),
            before = history.size - days.size,
            against = days.map { it.costMinor },
        ) { index ->
            val point = days[index]
            val gain = point.valueMinor - point.costMinor
            ChartTip(
                formats.day(point.day, state.today),
                listOf(
                    TipLine(texts.whatTheyAreWorth, formats.money(point.valueMinor), palette.positive),
                    TipLine(texts.whatTheyCost, formats.money(point.costMinor), palette.textMuted),
                    TipLine(texts.difference, formats.money(gain, signed = true), color = gainColor(gain)),
                ),
            )
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Muted(formats.day(history.first().day, state.today))
            if (history.size > 1) Muted(formats.day(history.last().day, state.today))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LegendLine(texts.whatTheyAreWorth, palette.positive, dashed = false)
            LegendLine(texts.whatTheyCost, palette.textMuted, dashed = true)
        }
    }
}

/** `+24,55 € (+3,15 %) sin vender`, in the color of what it is. */
@Composable
fun GainText(
    gainMinor: Long,
    costMinor: Long,
    modifier: Modifier = Modifier,
) {
    val formats = LocalFormats.current
    CellText(
        LocalTexts.current.unsold(
            formats.money(gainMinor, signed = true),
            formats.share(gainMinor, costMinor),
        ),
        modifier,
        color = gainColor(gainMinor),
        weight = FontWeight.SemiBold,
        size = 15.sp,
    )
}

@Composable
fun gainColor(gainMinor: Long): Color {
    val palette = LocalPalette.current
    return when {
        gainMinor < 0 -> palette.danger
        gainMinor > 0 -> palette.positive
        else -> palette.textMuted
    }
}

/** The money of the investment accounts that is not in any fund. */
@Composable
private fun WaitingPanel(
    state: AppState,
    data: InvestmentsData,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val accounts = data.payingAccounts
    Panel(modifier, texts.waitingMoney, spacing = 8.dp) {
        Heading(
            LocalFormats.current.money(accounts.sumOf { it.balanceMinor }),
            Modifier.testTag("waiting-money"),
            size = 28.sp,
        )
        Muted(texts.waitingMoneyNote)
        val path = accounts.singleOrNull()?.let { TransactionQuery(Period.All, accountId = it.id).toPath() }
        Row(Modifier.offset(x = (-8).dp)) {
            LinkButton(
                if (path == null) texts.seeAccounts else texts.seeAccount,
                { state.goTo(path ?: Page.ACCOUNTS.path) },
                "see-account",
            )
        }
        if (LocalNarrow.current) {
            SecondaryButton(
                texts.loadPrices,
                { state.goTo(pricesPath()) },
                Modifier.fillMaxWidth().testTag("load-prices"),
            )
        }
    }
}

/** What the sales of this year gained. */
@Composable
private fun SalesPanel(
    state: AppState,
    funds: List<FundDto>,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val year = state.today.take(4).toInt()
    val sales = funds.flatMap { it.sales }.filter { it.isOf(year) }
    val gain = sales.flatMap { it.lots }.sumOf { it.proceedsMinor - it.costMinor }
    val see: @Composable () -> Unit = {
        LinkButton(texts.see, { state.goTo(salesPath(year)) }, "see-sales", description = texts.salesOf(year))
    }
    Panel(modifier, texts.salesOf(year), see, spacing = 8.dp) {
        Heading(
            LocalFormats.current.money(gain, signed = true),
            Modifier.testTag("year-gain"),
            size = 28.sp,
            color = gainColor(gain),
        )
        Muted(if (sales.isEmpty()) texts.noSales(year) else texts.gainedIn(sales.size))
    }
}

@Composable
private fun FundsPanel(
    state: AppState,
    funds: List<FundDto>,
    modifier: Modifier,
    onNew: () -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val button: @Composable () -> Unit = {
        SecondaryButton(texts.newFund, onNew, Modifier.testTag("new-fund"))
    }
    Panel(modifier, texts.funds, button, spacing = 4.dp, scrolls = true) {
        funds.forEach { fund ->
            ListRow(
                fund.name,
                if (fund.orders.isEmpty()) {
                    "${texts.noOrders} · ${fund.isin}"
                } else {
                    "${texts.unitsOf(formats.units(fund.units))} · ${fund.isin}"
                },
                action = RowAction("fund-${fund.name}", fund.name) { state.goTo(fundPath(fund.id)) },
                icon = { Disc(Glyph.TREND) },
            ) {
                val value = fund.valueMinor
                Column(horizontalAlignment = Alignment.End) {
                    RowAmount(value?.let { formats.money(it) } ?: texts.noValue)
                    if (value != null && fund.costMinor > 0) {
                        val gain = value - fund.costMinor
                        CellText(
                            formats.share(gain, fund.costMinor),
                            color = gainColor(gain),
                            weight = FontWeight.SemiBold,
                        )
                    }
                }
                Chevron()
            }
        }
    }
}

/** The orders of every fund, the newest first. */
@Composable
private fun OrdersPanel(
    state: AppState,
    funds: List<FundDto>,
    modifier: Modifier,
    onEdit: (OrderDto) -> Unit,
) {
    val texts = LocalTexts.current
    val phone = LocalNarrow.current
    // On a computer the list scrolls in its panel.
    var all by remember { mutableStateOf(!phone) }
    val orders = funds.flatMap { fund -> fund.orders.map { fund to it } }.sortedByDescending { it.second.date }
    val more: @Composable () -> Unit = {
        if (!all && orders.size > SHOWN_ORDERS) {
            LinkButton(texts.seeAllOf(orders.size), { all = true }, "all-orders")
        }
    }
    Panel(modifier, texts.orders, more, spacing = 4.dp, scrolls = true) {
        if (orders.isEmpty()) EmptyState(texts.noOrders, texts.noOrdersNote)
        orders.take(if (all) orders.size else SHOWN_ORDERS).forEach { (fund, order) ->
            OrderRow(state, order, fund.name.takeIf { funds.size > 1 }, onEdit)
        }
    }
}

@Composable
private fun OrderRow(
    state: AppState,
    order: OrderDto,
    fundName: String?,
    onEdit: (OrderDto) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val name = if (order.side == BUY) texts.purchase else texts.sale
    val day = formats.day(order.date, state.today)
    ListRow(
        listOfNotNull(name, fundName).joinToString(" · "),
        "$day · ${texts.unitsAt(formats.units(order.units), formats.price(order.price))}",
        action = RowAction("order-${order.id}", "${texts.edit} $name, $day") { onEdit(order) },
        icon = { Disc(if (order.side == BUY) Glyph.DOWN else Glyph.UP) },
    ) {
        RowAmount(formats.money(if (order.side == BUY) -order.amountMinor else order.amountMinor, signed = true))
        Chevron()
    }
}
