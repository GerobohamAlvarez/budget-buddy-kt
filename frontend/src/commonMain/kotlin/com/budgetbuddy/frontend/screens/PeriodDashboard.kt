package com.budgetbuddy.frontend.screens

import kotlin.math.roundToLong
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.CategorySpendingDto
import com.budgetbuddy.api.PeriodReportDto
import com.budgetbuddy.api.PeriodSpendingDto
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Period
import com.budgetbuddy.frontend.i18n.monthsIn
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.AreaChart
import com.budgetbuddy.frontend.ui.CategoryDisc
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.ChartTip
import com.budgetbuddy.frontend.ui.DataTable
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.SideBySide
import com.budgetbuddy.frontend.ui.TableColumn
import com.budgetbuddy.frontend.ui.TipLine
import com.budgetbuddy.frontend.ui.fillsPage

private const val MONTHS_OF_YEAR = 12

/** An average by month of less than this says nothing new. */
private const val LEAST_MONTHS = 1.5

/** What the dashboard shows of anything that is not a month. */
class PeriodData(
    val report: PeriodReportDto,
    val latest: List<TransactionDto>,
    override val accounts: List<AccountDto>,
    override val categories: List<CategoryDto>,
) : Recordable {
    val months: Double = monthsIn(report.from, report.to)
    val hasAverage: Boolean = months >= LEAST_MONTHS

    fun monthly(amountMinor: Long): Long = (amountMinor / months).roundToLong()
}

suspend fun AppState.loadPeriod(period: Period): PeriodData =
    coroutineScope {
        val report = async { api.periodReport(period.from(today), period.to(today), period.against(today)) }
        val latest = async { api.transactions(TransactionQuery(period).toFilter(today), MORE_LATEST) }
        val accounts = async { api.accounts() }
        val categories = async { api.categories() }
        PeriodData(report.await(), latest.await().items, accounts.await(), categories.await())
    }

@Composable
fun PeriodOverview(
    state: AppState,
    period: Period,
    data: PeriodData,
) {
    val report = data.report
    val monthly: (Long) -> Long? = { amount -> data.monthly(amount).takeIf { data.hasAverage } }
    val spending =
        report.spending.filter { it.amountMinor > 0 }.map {
            CategorySpendingDto(
                it.category,
                it.amountMinor,
            )
        }
    val see = TransactionQuery(period)
    if (LocalNarrow.current) {
        val whole = Modifier.fillMaxWidth()
        WorthPanel(state, report, whole)
        PeriodCards(state, period, report)
        if (data.hasAverage) AveragesPanel(data, whole)
        SpendingPanel(spending, whole, monthly)
        ChangesPanel(state, period, report, whole)
        BarsPanel(barsOf(report), LocalTexts.current.balanceOfPeriod, report.saved, whole)
        LatestPanel(state, see, data.latest.take(LATEST), whole)
        return
    }
    when (state.tabs[Page.DASHBOARD]) {
        SPENDING -> {
            SpendingPanel(spending, Modifier.fillsPage(), monthly)
        }

        COMPARISON -> {
            ChangesPanel(state, period, report, Modifier.fillsPage())
        }

        HISTORY -> {
            SideBySide(
                1f to { BarsPanel(barsOf(report), LocalTexts.current.balanceOfPeriod, report.saved, it) },
                1f to { LatestPanel(state, see, data.latest, it) },
                fills = true,
            )
        }

        else -> {
            Row(Modifier.fillsPage(420.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    WorthPanel(state, report, Modifier.weight(1f))
                    PeriodCards(state, period, report)
                }
                if (data.hasAverage) AveragesPanel(data, Modifier.width(290.dp).fillMaxHeight())
            }
        }
    }
}

private val PeriodReportDto.saved get() = current.incomeMinor - current.expenseMinor

/** The net worth along the period, and what it changed. */
@Composable
private fun WorthPanel(
    state: AppState,
    report: PeriodReportDto,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    val phone = LocalNarrow.current
    val worth = report.worth
    val last = worth.last()
    val change = last.netWorthMinor - worth.first().netWorthMinor
    Panel(modifier, texts.yourMoney, spacing = 8.dp) {
        Column {
            Muted(formats.day(last.day, state.today), size = 16.sp)
            Heading(
                formats.money(last.netWorthMinor),
                Modifier.testTag("net-worth"),
                size = if (phone) 38.sp else 46.sp,
            )
            Text(
                texts.inThePeriod(formats.money(change, signed = true)),
                Modifier.testTag("month-change"),
                color = if (change < 0) palette.danger else palette.positive,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        AreaChart(
            worth.map { it.netWorthMinor },
            palette.positive,
            "${texts.yourMoney}: " +
                worth.joinToString { "${formats.day(it.day, state.today)} ${formats.money(it.netWorthMinor)}" },
            Modifier.padding(top = 8.dp).then(if (phone) Modifier.height(200.dp) else Modifier.weight(1f)),
        ) { index ->
            val point = worth[index]
            ChartTip(
                formats.day(point.day, state.today),
                listOf(TipLine(texts.yourMoney, formats.money(point.netWorthMinor), palette.positive)),
            )
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Muted(formats.day(worth.first().day, state.today))
            Muted(formats.day(last.day, state.today))
        }
        last.fundsMinor?.let { Breakdown(last.netWorthMinor, it, last.fundsCostMinor ?: 0) }
    }
}

@Composable
private fun PeriodCards(
    state: AppState,
    period: Period,
    report: PeriodReportDto,
) {
    val before = period.previousName(state.today)
    SummaryCards(
        report.current.incomeMinor,
        report.current.expenseMinor,
        // Of everything there is nothing before to talk about.
        if (before == null) null else report.previous?.incomeMinor ?: 0,
        if (before == null) null else report.previous?.expenseMinor ?: 0,
        before.orEmpty(),
    )
}

/** What the period is compared with, as it goes in `frente a…`. */
@Composable
private fun Period.previousName(today: String): String? {
    val texts = LocalTexts.current
    return when (this) {
        Period.All -> null
        Period.YearToDate -> texts.sameDatesOf(today.take(4).toInt() - 1)
        Period.LastYear -> texts.twelveMonthsBefore
        is Period.Between -> year?.let { (it.toInt() - 1).toString() } ?: texts.periodBefore
        is Period.Month -> texts.periodBefore
    }
}

@Composable
private fun AveragesPanel(
    data: PeriodData,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val current = data.report.current
    val saved = data.monthly(data.report.saved)
    Panel(modifier, texts.monthlyAverage, spacing = 18.dp) {
        listOf(
            Triple("income", texts.incomes, formats.money(data.monthly(current.incomeMinor))),
            Triple("expense", texts.expenses, formats.money(data.monthly(current.expenseMinor))),
            Triple("saved", texts.saving, formats.money(saved, signed = true)),
        ).forEach { (tag, name, amount) ->
            Column {
                Muted(name)
                Heading(
                    amount,
                    Modifier.testTag("average-$tag"),
                    size = 23.sp,
                    color = if (tag == "saved") gainColor(saved) else LocalPalette.current.text,
                )
            }
        }
    }
}

/** What was spent in each category in the period and in the one before. */
@Composable
private fun ChangesPanel(
    state: AppState,
    period: Period,
    report: PeriodReportDto,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val before = period.previousName(state.today)
    if (before == null || report.previous == null) {
        if (!LocalNarrow.current) Panel { EmptyState(texts.nothingToCompare, texts.nothingToCompareNote) }
        return
    }
    val rows = report.spending.sortedByDescending { it.amountMinor - it.previousMinor }
    Panel(modifier, texts.spendingAgainst(before), spacing = 6.dp) {
        if (LocalNarrow.current) {
            rows.forEach {
                ListRow(
                    it.category.name,
                    texts.beforeIt(formats.money(it.previousMinor)),
                    Modifier.testTag("change-${it.category.name}"),
                    icon = { CategoryDisc(it.category) },
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        RowAmount(formats.money(it.amountMinor))
                        Change(it)
                    }
                }
            }
            return@Panel
        }
        val columns =
            listOf(
                TableColumn(texts.category, 1.6f),
                TableColumn(texts.before, 1f, alignEnd = true),
                TableColumn(texts.inPeriod, 1f, alignEnd = true),
                TableColumn(texts.difference, 1.1f, alignEnd = true),
            )
        DataTable(columns, rows, { "change-${it.category.name}" }, Modifier.weight(1f), true) { row, column ->
            when (column) {
                0 -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CategoryDisc(row.category, 32.dp)
                        CellText(row.category.name, weight = FontWeight.SemiBold)
                    }
                }

                1 -> {
                    CellText(formats.money(row.previousMinor), color = LocalPalette.current.textMuted)
                }

                2 -> {
                    CellText(formats.money(row.amountMinor), weight = FontWeight.SemiBold)
                }

                else -> {
                    Change(row)
                }
            }
        }
    }
}

@Composable
private fun Change(row: PeriodSpendingDto) = SpendingDifference(row.category.name, row.amountMinor - row.previousMinor)

/** A bar for each month, or for each year if they are too many. */
@Composable
private fun barsOf(report: PeriodReportDto): List<Bars> {
    val formats = LocalFormats.current
    if (report.months.size <= MONTHS_OF_YEAR) {
        return report.months.map {
            Bars(
                formats.monthName(it.month),
                formats.month(it.month),
                it.incomeMinor,
                it.expenseMinor,
            )
        }
    }
    return report.months.groupBy { it.month.take(4) }.map { (year, months) ->
        Bars(year, year, months.sumOf { it.incomeMinor }, months.sumOf { it.expenseMinor })
    }
}
