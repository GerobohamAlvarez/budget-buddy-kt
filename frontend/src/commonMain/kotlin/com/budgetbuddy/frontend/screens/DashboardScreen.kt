package com.budgetbuddy.frontend.screens

import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import io.ktor.http.parseQueryString

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.BudgetDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.CategorySpendingDto
import com.budgetbuddy.api.EvolutionMonthDto
import com.budgetbuddy.api.ForecastDto
import com.budgetbuddy.api.MonthlySummaryDto
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionFilterDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.plusMonths
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.BarChart
import com.budgetbuddy.frontend.ui.BarGroup
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.Donut
import com.budgetbuddy.frontend.ui.DonutSlice
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.LineChart
import com.budgetbuddy.frontend.ui.LineSeries
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.MonthSwitch
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.colorOf

private const val LATEST = 5
private const val MAX_SLICES = 6

private class DashboardData(
    val summary: MonthlySummaryDto,
    val budgets: List<BudgetDto>,
    val evolution: List<EvolutionMonthDto>,
    val forecast: ForecastDto?,
    val latest: List<TransactionDto>,
    val accounts: List<AccountDto>,
    val categories: List<CategoryDto>,
)

@Composable
fun DashboardScreen(state: AppState) {
    val texts = LocalTexts.current
    val month = parseQueryString(state.location.substringAfter('?', ""))["month"] ?: state.today.take(7)
    var version by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    PageHeader(texts.dashboard, texts.dashboardSubtitle) {
        MonthSwitch(month) { state.goTo("${Page.DASHBOARD.path}?month=$it") }
        PrimaryButton("+ ${texts.newTransaction}", { creating = true }, Modifier.testTag("new-transaction"))
    }
    Loaded(state, month, version, load = { state.loadDashboard(month) }) { data ->
        if (data.accounts.isEmpty()) {
            Panel {
                EmptyState(texts.welcome, texts.welcomeNote) {
                    PrimaryButton(texts.newAccount, { state.open(Page.ACCOUNTS) }, Modifier.testTag("go-accounts"))
                }
            }
        } else {
            BudgetWarning(data.budgets)
            SummaryCards(data.summary)
            ForecastPanel(state, data.forecast)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                SpendingPanel(data.summary.spending, Modifier.weight(1f))
                BudgetsPanel(state, data.budgets, Modifier.weight(1f))
            }
            EvolutionPanel(data.evolution)
            LatestPanel(state, month, data.latest)
        }
        if (creating) {
            TransactionDialog(state, null, data.accounts, data.categories) { changed ->
                creating = false
                if (changed) version++
            }
        }
    }
}

private suspend fun AppState.loadDashboard(month: String): DashboardData =
    coroutineScope {
        val summary = async { api.monthlySummary(month) }
        val budgets = async { api.budgets(month) }
        val evolution = async { api.evolution(month) }
        val forecast = async { api.forecast() }
        val latest = async { api.transactions(TransactionFilterDto(month), LATEST) }
        val accounts = async { api.accounts() }
        val categories = async { api.categories() }
        DashboardData(
            summary.await(),
            budgets.await(),
            evolution.await(),
            forecast.await(),
            latest.await().items,
            accounts.await(),
            categories.await(),
        )
    }

@Composable
private fun BudgetWarning(budgets: List<BudgetDto>) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current

    fun names(level: String) = budgets.filter { it.level == level }.joinToString { it.category.name }
    val messages =
        listOfNotNull(
            names("exceeded").ifEmpty { null }?.let(texts::budgetsExceeded),
            names("warning").ifEmpty { null }?.let(texts::budgetsNear),
        )
    if (messages.isEmpty()) return
    val shape = RoundedCornerShape(10.dp)
    Text(
        messages.joinToString(" "),
        Modifier
            .fillMaxWidth()
            .background(palette.warningSurface, shape)
            .border(1.dp, palette.warningBorder, shape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("budget-warning"),
        color = palette.warningText,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
private fun SummaryCards(summary: MonthlySummaryDto) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    val current = summary.current
    val previous = summary.previous
    val balance = current.incomeMinor - current.expenseMinor
    val pending = summary.pending
    val rate =
        when {
            current.incomeMinor == 0L && current.expenseMinor == 0L -> texts.noMovement
            balance < 0 -> texts.overspent
            else -> texts.savingsRate((balance * 100 / current.incomeMinor).toInt())
        }
    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        val card = Modifier.weight(1f).fillMaxHeight()
        SummaryCard(
            texts.incomes,
            current.incomeMinor,
            texts.change(current.incomeMinor, previous.incomeMinor, previous.month),
            "income",
            palette.accent,
            card,
        )
        SummaryCard(
            texts.expenses,
            current.expenseMinor,
            texts.change(current.expenseMinor, previous.expenseMinor, previous.month),
            "expense",
            palette.expense,
            card,
        )
        SummaryCard(texts.balance, balance, rate, "balance", palette.text, card)
        SummaryCard(
            texts.pendingOfMonth,
            pending.incomeMinor - pending.expenseMinor,
            if (pending.count == 0) texts.nothingPending else texts.pendingCount(pending.count),
            "pending",
            palette.textMuted,
            card,
        )
    }
}

/** `+4 % frente a noviembre`. */
private fun Texts.change(
    current: Long,
    previous: Long,
    previousMonth: String,
): String {
    val month = inSentence(monthNames[previousMonth.takeLast(2).toInt() - 1])
    if (previous == 0L) return nothingBefore(month)
    val change = ((current - previous) * 100.0 / previous).roundToInt()
    val sign =
        when {
            change > 0 -> "+"
            change < 0 -> "−"
            else -> ""
        }
    return comparedTo(
        sign + percent(change.absoluteValue),
        month,
    )
}

@Composable
private fun SummaryCard(
    title: String,
    amountMinor: Long,
    note: String,
    tag: String,
    color: Color,
    modifier: Modifier,
) {
    Panel(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Muted(title, size = 14.sp)
            Heading(
                LocalFormats.current.money(amountMinor),
                Modifier.testTag("summary-$tag"),
                size = 24.sp,
                color = color,
            )
            Muted(note, size = 13.sp)
        }
    }
}

@Composable
private fun ForecastPanel(
    state: AppState,
    forecast: ForecastDto?,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    Panel(Modifier.fillMaxWidth(), texts.forecast) {
        if (forecast == null) {
            Muted(texts.noForecast, Modifier.testTag("no-forecast"))
            return@Panel
        }
        val target = texts.about(formats.roughMoney(forecast.targetMinor))
        val on = texts.inYourAccounts(formats.date("${forecast.targetMonth}-31"))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Heading(target, Modifier.testTag("forecast"), size = 28.sp)
            Muted(on, Modifier.padding(bottom = 3.dp))
        }
        Muted(texts.forecastNote(forecast.history.size, formats.roughMoney(forecast.monthlySavingMinor)))
        val current = state.today.take(7)
        val past = forecast.history.filter { it.month < current }
        val months =
            past.map { it.month } +
                generateSequence(current) { plusMonths(it, 1) }.takeWhile { it <= forecast.targetMonth }
        val every = (months.size + 8) / 9
        val labels =
            months.mapIndexed { index, month ->
                when {
                    month == current -> texts.today
                    (index - past.size) % every == 0 -> formats.shortMonth(month)
                    else -> ""
                }
            }
        val ahead = months.size - past.size - 1
        val empty = List(past.size) { null }
        LineChart(
            labels,
            listOf(
                LineSeries(
                    palette.accent,
                    empty + forecast.todayMinor + List(ahead) { i -> forecast.targetMinor.takeIf { i == ahead - 1 } },
                    dashed = true,
                ),
                LineSeries(palette.text, past.map { it.balanceMinor } + forecast.todayMinor),
            ),
            "${texts.forecast}: $target, $on",
            formats::roughMoney,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(palette.text, texts.actual)
            Legend(palette.accent, texts.projected)
        }
    }
}

@Composable
private fun Legend(
    color: Color,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).background(color, RoundedCornerShape(3.dp)))
        Muted(text, size = 13.sp)
    }
}

@Composable
private fun SpendingPanel(
    spending: List<CategorySpendingDto>,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    Panel(modifier, texts.spendingByCategory) {
        if (spending.isEmpty()) {
            Muted(texts.noSpending, Modifier.testTag("no-spending"))
            return@Panel
        }
        val shown = if (spending.size > MAX_SLICES) spending.take(MAX_SLICES - 1) else spending
        val rest = spending.drop(shown.size).sumOf { it.amountMinor }
        val slices =
            shown.map { Triple(it.category.name, colorOf(it.category.color), it.amountMinor) } +
                listOfNotNull(Triple(texts.others, palette.textMuted, rest).takeIf { rest > 0 })
        val total = spending.sumOf { it.amountMinor }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Donut(
                slices.map { DonutSlice(it.second, it.third) },
                "${texts.spendingByCategory}: " + slices.joinToString { "${it.first} ${formats.money(it.third)}" },
                Modifier.size(150.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                slices.forEach { (name, color, amount) ->
                    Row(
                        Modifier.testTag("spending-$name"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(12.dp).background(color, RoundedCornerShape(4.dp)))
                        CellText(name, Modifier.weight(1f))
                        CellText(formats.money(amount), weight = FontWeight.SemiBold)
                        Muted(
                            texts.percent((amount * 100.0 / total).roundToInt()),
                            Modifier.widthIn(min = 38.dp),
                            13.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetsPanel(
    state: AppState,
    budgets: List<BudgetDto>,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    Panel(modifier, texts.budgets) {
        if (budgets.isEmpty()) Muted(texts.noBudgetsYet)
        budgets.sortedByDescending { it.percentage }.take(LATEST).forEach {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CellText(it.category.name, weight = FontWeight.SemiBold)
                BudgetProgress(it)
            }
        }
        LinkButton(texts.manageBudgets, { state.open(Page.BUDGETS) }, "go-budgets")
    }
}

@Composable
private fun EvolutionPanel(evolution: List<EvolutionMonthDto>) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    val last = evolution.last()
    Panel(Modifier.fillMaxWidth(), texts.lastMonths) {
        BarChart(
            evolution.map { BarGroup(formats.shortMonth(it.month), it.incomeMinor, it.expenseMinor) },
            palette.accent,
            palette.gold,
            "${texts.lastMonths}: " +
                evolution.joinToString {
                    "${formats.month(it.month)} +${formats.money(it.incomeMinor)} −${formats.money(it.expenseMinor)}"
                },
            formats::roughMoney,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(palette.accent, texts.incomes)
            Legend(palette.gold, texts.expenses)
        }
        HorizontalDivider(color = palette.border)
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Trend(
                texts.savedInPeriod,
                evolution.map { it.month to it.savedMinor },
                last.savedMinor,
                "saved",
                Modifier.weight(1f),
            )
            Trend(
                texts.netWorth,
                evolution.map { it.month to it.netWorthMinor },
                last.netWorthMinor,
                "worth",
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Trend(
    title: String,
    values: List<Pair<String, Long>>,
    lastMinor: Long,
    tag: String,
    modifier: Modifier,
) {
    val formats = LocalFormats.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Muted(title, size = 13.sp)
        Heading(formats.money(lastMinor), Modifier.testTag("evolution-$tag"), size = 20.sp)
        LineChart(
            values.mapIndexed { index, (month, _) -> if (index % 3 == 2) formats.shortMonth(month) else "" },
            listOf(LineSeries(LocalPalette.current.accent, values.map { it.second })),
            "$title: ${formats.money(lastMinor)}",
            formats::roughMoney,
        )
    }
}

@Composable
private fun LatestPanel(
    state: AppState,
    month: String,
    latest: List<TransactionDto>,
) {
    val texts = LocalTexts.current
    Panel(Modifier.fillMaxWidth(), texts.latestTransactions) {
        if (latest.isEmpty()) Muted(texts.noMovement) else TransactionTable(latest)
        LinkButton(texts.seeAll, { state.goTo(TransactionQuery(month).toPath()) }, "see-all")
    }
}
