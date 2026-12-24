package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.FundDto
import com.budgetbuddy.api.PriceDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.DataTable
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.NewButton
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.Pills
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.TableColumn
import com.budgetbuddy.frontend.ui.fillsPage

private const val SHOWN_PRICES = 10
private const val LOTS = "lots"
private const val PRICES = "prices"

/** One fund: what is left of each purchase, and its prices. */
@Composable
fun FundScreen(
    state: AppState,
    fund: FundDto,
    data: InvestmentsData,
    onChange: () -> Unit,
) {
    val texts = LocalTexts.current
    var editing by remember { mutableStateOf(false) }
    var ordering by remember { mutableStateOf(false) }

    fun close(changed: Boolean) {
        editing = false
        ordering = false
        if (changed) onChange()
    }
    val account = data.accountOf(fund)?.name.orEmpty()
    InvestmentsSubpage(state, fund.name, "${fund.isin} · ${texts.paidFrom(account)}") {
        // On a phone it goes below, to leave room for the name.
        if (!LocalNarrow.current) {
            SecondaryButton(texts.edit, { editing = true }, Modifier.testTag("edit-fund"))
        }
        NewButton(texts.newOrder, texts.newOrderShort, "new-order") { ordering = true }
    }
    if (LocalNarrow.current) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Muted("${fund.isin} · ${texts.paidFrom(account)}", Modifier.weight(1f))
            LinkButton(texts.edit, { editing = true }, "edit-fund")
        }
    }
    Figures(state, fund)
    if (LocalNarrow.current) {
        LotsPanel(fund, Modifier)
        PricesPanel(state, fund, Modifier, onChange)
    } else {
        var part by remember { mutableStateOf(LOTS) }
        Pills(listOf(LOTS to texts.tabLots, PRICES to texts.unitPrice), part, { part = it }, "tab")
        if (part == LOTS) {
            LotsPanel(fund, Modifier.fillsPage())
        } else {
            PricesPanel(state, fund, Modifier.fillsPage(), onChange)
        }
    }
    if (editing) FundDialog(state, fund, data, ::close)
    if (ordering) OrderDialog(state, null, fund, data, ::close)
}

/** A figure with its name above and what it means below. */
private class Figure(
    val name: String,
    val value: String,
    val note: String,
    val color: Color? = null,
)

@Composable
private fun Figures(
    state: AppState,
    fund: FundDto,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val value = fund.valueMinor
    val gain = value?.minus(fund.costMinor)
    val price = fund.price
    val buys = fund.orders.count { it.side == BUY }
    val figures =
        listOf(
            Figure(
                texts.value,
                value?.let { formats.money(it) } ?: texts.noValue,
                if (price == null) {
                    texts.noValueNote
                } else {
                    texts.eachOn(
                        formats.price(price),
                        texts.inSentence(formats.day(fund.priceOn.orEmpty(), state.today)),
                    )
                },
            ),
            Figure(texts.units, formats.units(fund.units), texts.orderCount(buys, fund.orders.size - buys)),
            Figure(texts.cost, formats.money(fund.costMinor), texts.costNote),
            Figure(
                texts.gain,
                gain?.let { formats.money(it, signed = true) } ?: "—",
                gain?.let { texts.shareUnsold(formats.share(it, fund.costMinor)) } ?: texts.noValue,
                gain?.let { gainColor(it) },
            ),
        )
    figures.chunked(if (LocalNarrow.current) 2 else figures.size).forEach { row ->
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            row.forEach { figure ->
                Panel(Modifier.weight(1f).fillMaxHeight(), spacing = 4.dp) {
                    Muted(figure.name)
                    Heading(
                        figure.value,
                        Modifier.testTag("figure-${figure.name}"),
                        size = if (LocalNarrow.current) 21.sp else 25.sp,
                        color = figure.color ?: LocalPalette.current.text,
                    )
                    Muted(figure.note)
                }
            }
        }
    }
}

/** What is left of each purchase; a sale takes the oldest units first. */
@Composable
private fun LotsPanel(
    fund: FundDto,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    Panel(modifier, texts.lots, spacing = 4.dp) {
        if (fund.lots.isEmpty()) {
            EmptyState(texts.noUnits, texts.noOrdersNote)
            return@Panel
        }
        Muted(texts.lotsNote)
        if (LocalNarrow.current) {
            fund.lots.forEach { lot ->
                val gain = lot.valueMinor?.minus(lot.costMinor)
                ListRow(
                    formats.shortDay(lot.boughtOn),
                    texts.unitsAt(formats.units(lot.units), formats.price(lot.price)),
                    icon = { Disc(Glyph.DOWN) },
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        RowAmount(formats.money(lot.valueMinor ?: lot.costMinor))
                        gain?.let {
                            CellText(
                                formats.money(it, signed = true),
                                color = gainColor(it),
                                weight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            return@Panel
        }
        val columns =
            listOf(
                TableColumn(texts.purchase, 1.3f),
                TableColumn(texts.unitsLeft, 1.3f, alignEnd = true),
                TableColumn(texts.price, 1f, alignEnd = true),
                TableColumn(texts.cost, 1f, alignEnd = true),
                TableColumn(texts.worthNow, 1f, alignEnd = true),
                TableColumn(texts.gain, 1f, alignEnd = true),
            )
        DataTable(columns, fund.lots, { "lot-${it.boughtOn}" }, Modifier.weight(1f), true) { lot, column ->
            val gain = lot.valueMinor?.minus(lot.costMinor)
            when (column) {
                0 -> {
                    CellText(formats.shortDay(lot.boughtOn), weight = FontWeight.SemiBold, size = 15.sp)
                }

                1 -> {
                    CellText(formats.units(lot.units), size = 15.sp)
                }

                2 -> {
                    CellText(formats.price(lot.price), size = 15.sp)
                }

                3 -> {
                    CellText(formats.money(lot.costMinor), size = 15.sp)
                }

                4 -> {
                    CellText(lot.valueMinor?.let { formats.money(it) } ?: "—", size = 15.sp)
                }

                else -> {
                    CellText(
                        gain?.let { formats.money(it, signed = true) } ?: "—",
                        color = gainColor(gain ?: 0),
                        weight = FontWeight.SemiBold,
                        size = 15.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PricesPanel(
    state: AppState,
    fund: FundDto,
    modifier: Modifier,
    onChange: () -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val narrow = LocalNarrow.current
    // On a computer the list scrolls in its panel.
    var all by remember { mutableStateOf(!narrow) }
    var adding by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf<PriceDto?>(null) }

    fun close(changed: Boolean) {
        adding = false
        edited = null
        if (changed) onChange()
    }
    val buttons: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(texts.addPrice, { adding = true }, Modifier.testTag("add-price"))
            SecondaryButton(texts.loadCsv, { state.goTo(pricesPath(fund.id)) }, Modifier.testTag("load-prices"))
        }
    }
    Panel(modifier, texts.unitPrice, { if (!narrow) buttons() }, spacing = 4.dp, scrolls = true) {
        if (narrow) buttons()
        // The fund changes when one of its prices does.
        Loaded(state, fund, load = { state.api.prices(fund.id) }) { prices ->
            Column {
                if (prices.isEmpty()) EmptyState(texts.noPrices, texts.noPricesNote)
                prices.take(if (all) prices.size else SHOWN_PRICES).forEach { price ->
                    val day = formats.day(price.date, state.today)
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Muted(day, Modifier.weight(1f), size = 15.sp)
                        RowAmount(formats.price(price.price))
                        LinkButton(
                            texts.correct,
                            { edited = price },
                            "correct-${price.date}",
                            description = "${texts.correct} $day",
                        )
                    }
                }
                if (!all && prices.size > SHOWN_PRICES) {
                    LinkButton(texts.seeAllOf(prices.size), { all = true }, "all-prices")
                }
            }
        }
    }
    if (adding) PriceDialog(state, fund, null, ::close)
    edited?.let { PriceDialog(state, fund, it, ::close) }
}
