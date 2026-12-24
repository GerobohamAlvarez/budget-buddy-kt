package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.FundDto
import com.budgetbuddy.api.SaleDto
import com.budgetbuddy.api.SoldLotDto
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
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.RoundButton
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.ScrollArea
import com.budgetbuddy.frontend.ui.TableColumn
import com.budgetbuddy.frontend.ui.fillsPage

/** The units of a purchase that a sale took; [first] is the row that says which sale it is. */
private class SoldRow(
    val sale: SaleDto,
    val lot: SoldLotDto,
    val first: Boolean,
) {
    val gainMinor get() = lot.proceedsMinor - lot.costMinor
}

fun SaleDto.isOf(year: Int): Boolean = soldOn.take(4) == year.toString()

/** What the sales of a year gained, each one with the purchases its units come from. */
@Composable
fun SalesScreen(
    state: AppState,
    funds: List<FundDto>,
    year: Int,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val sold =
        funds
            .map { fund -> fund to fund.sales.filter { it.isOf(year) }.sortedBy { it.soldOn } }
            .filter { (_, sales) -> sales.isNotEmpty() }
    InvestmentsSubpage(state, texts.sales, texts.salesSubtitle) {
        YearSwitch(year) { state.goTo(salesPath(it)) }
    }
    if (sold.isEmpty()) {
        Panel { EmptyState(texts.noSales(year), texts.noSalesNote) }
        return
    }
    val lots = sold.flatMap { (_, sales) -> sales.flatMap { it.lots } }
    val proceeds = lots.sumOf { it.proceedsMinor }
    val cost = lots.sumOf { it.costMinor }
    Panel {
        val narrow = LocalNarrow.current
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(
                Triple("proceeds", texts.proceeds, formats.money(proceeds)),
                Triple("cost", texts.cost, formats.money(cost)),
                Triple("gain", texts.gain, formats.money(proceeds - cost, signed = true)),
            ).forEach { (tag, name, amount) ->
                Column(Modifier.weight(1f)) {
                    Muted(name)
                    Heading(
                        amount,
                        Modifier.testTag("sales-$tag"),
                        size = if (narrow) 18.sp else 29.sp,
                        color = if (tag == "gain") gainColor(proceeds - cost) else LocalPalette.current.text,
                    )
                }
            }
        }
    }
    val tables: @Composable () -> Unit = {
        sold.forEach { (fund, sales) ->
            val rows = sales.flatMap { sale -> sale.lots.mapIndexed { index, lot -> SoldRow(sale, lot, index == 0) } }
            Panel(title = fund.name, spacing = 4.dp) { if (LocalNarrow.current) SoldList(rows) else SoldTable(rows) }
        }
    }
    if (LocalNarrow.current) tables() else ScrollArea(Modifier.fillsPage(), 16.dp) { tables() }
    Muted(texts.salesNote, size = 13.sp)
}

@Composable
private fun SoldTable(rows: List<SoldRow>) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val columns =
        listOf(
            TableColumn(texts.sale, 1.4f),
            TableColumn(texts.boughtOn, 1.2f),
            TableColumn(texts.units, 1.1f, alignEnd = true),
            TableColumn(texts.cost, 1f, alignEnd = true),
            TableColumn(texts.proceeds, 1f, alignEnd = true),
            TableColumn(texts.gain, 1f, alignEnd = true),
        )
    DataTable(columns, rows, { "sold-${it.sale.orderId}-${it.lot.boughtOn}" }) { row, column ->
        when (column) {
            0 -> {
                if (row.first) SaleDay(row.sale)
            }

            1 -> {
                CellText(formats.shortDay(row.lot.boughtOn), size = 15.sp)
            }

            2 -> {
                CellText(formats.units(row.lot.units), size = 15.sp)
            }

            3 -> {
                CellText(formats.money(row.lot.costMinor), size = 15.sp)
            }

            4 -> {
                CellText(formats.money(row.lot.proceedsMinor), size = 15.sp)
            }

            else -> {
                CellText(
                    formats.money(row.gainMinor, signed = true),
                    color = gainColor(row.gainMinor),
                    weight = FontWeight.SemiBold,
                    size = 15.sp,
                )
            }
        }
    }
}

/** The day that counts for the taxes and, if it is another one, the day the money came. */
@Composable
private fun SaleDay(sale: SaleDto) {
    val formats = LocalFormats.current
    Column {
        CellText(formats.shortDay(sale.soldOn), weight = FontWeight.SemiBold, size = 15.sp)
        if (sale.paidOn != sale.soldOn) {
            Muted(LocalTexts.current.moneyCameOn(formats.shortDay(sale.paidOn)), size = 13.sp)
        }
    }
}

@Composable
private fun SoldList(rows: List<SoldRow>) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    rows.forEach { row ->
        if (row.first) SaleDay(row.sale)
        ListRow(
            texts.boughtDay(formats.shortDay(row.lot.boughtOn)),
            "${texts.unitsOf(formats.units(row.lot.units))} · ${formats.money(row.lot.costMinor)}",
            icon = { Disc(Glyph.UP) },
        ) {
            Column(horizontalAlignment = Alignment.End) {
                RowAmount(formats.money(row.lot.proceedsMinor))
                CellText(
                    formats.money(row.gainMinor, signed = true),
                    color = gainColor(row.gainMinor),
                    weight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun YearSwitch(
    year: Int,
    onChange: (Int) -> Unit,
) {
    val texts = LocalTexts.current
    RoundButton(Glyph.PREVIOUS, texts.previousYear, "previous-year", { onChange(year - 1) })
    CellText(year.toString(), Modifier.testTag("year"), weight = FontWeight.SemiBold, size = 15.sp)
    RoundButton(Glyph.NEXT, texts.nextYear, "next-year", { onChange(year + 1) })
}
