package com.budgetbuddy.frontend.screens

import kotlin.math.absoluteValue
import kotlin.math.roundToInt
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.http.formUrlEncode
import io.ktor.http.parseQueryString

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.BudgetDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.CategorySpendingDto
import com.budgetbuddy.api.EvolutionMonthDto
import com.budgetbuddy.api.ForecastDto
import com.budgetbuddy.api.MonthComparisonDto
import com.budgetbuddy.api.MonthlySummaryDto
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionFilterDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Period
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.i18n.lastDayOf
import com.budgetbuddy.frontend.i18n.monthsBetween
import com.budgetbuddy.frontend.i18n.plusMonths
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.categoryColor
import com.budgetbuddy.frontend.ui.AreaChart
import com.budgetbuddy.frontend.ui.BarChart
import com.budgetbuddy.frontend.ui.BarGroup
import com.budgetbuddy.frontend.ui.CategoryDisc
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.ChartTip
import com.budgetbuddy.frontend.ui.Chevron
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.Donut
import com.budgetbuddy.frontend.ui.DonutSlice
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.FieldShape
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.MonthSwitch
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.PageTabs
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PeriodPills
import com.budgetbuddy.frontend.ui.PeriodSwitch
import com.budgetbuddy.frontend.ui.Pills
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.ShareBar
import com.budgetbuddy.frontend.ui.SideBySide
import com.budgetbuddy.frontend.ui.StillPage
import com.budgetbuddy.frontend.ui.TipLine
import com.budgetbuddy.frontend.ui.Tone
import com.budgetbuddy.frontend.ui.color
import com.budgetbuddy.frontend.ui.fillsPage
import com.budgetbuddy.frontend.ui.glyph
import com.budgetbuddy.frontend.ui.rememberSubmission

internal const val LATEST = 4
internal const val MORE_LATEST = 8
private const val GENERAL = "general"
internal const val SPENDING = "spending"
internal const val COMPARISON = "comparison"
internal const val HISTORY = "history"
private const val SHOWN_PENDING = 2
private const val SHOWN_ALERTS = 3
private val BEFORE_SYMBOL = Regex(" (?=[€%])")
private const val MAX_SLICES = 6
private const val BAR_MONTHS = 6

/** What a page needs to record a transaction. */
interface Recordable {
    val accounts: List<AccountDto>
    val categories: List<CategoryDto>
}

private class DashboardData(
    val summary: MonthlySummaryDto,
    val budgets: List<BudgetDto>,
    val evolution: List<EvolutionMonthDto>,
    val forecast: ForecastDto?,
    val latest: List<TransactionDto>,
    val pending: List<TransactionDto>,
    override val accounts: List<AccountDto>,
    override val categories: List<CategoryDto>,
    val comparison: MonthComparisonDto,
    val proposals: Int,
) : Recordable

@Composable
fun DashboardScreen(state: AppState) {
    val texts = LocalTexts.current
    val period = Period.of(parseQueryString(state.location.substringAfter('?', "")), state.today)
    var version by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    var starting by remember { mutableStateOf(false) }
    val narrow = LocalNarrow.current

    fun show(other: Period) = state.goTo("${Page.DASHBOARD.path}?" + other.parameters().formUrlEncode())
    if (starting) {
        PageHeader(texts.hello(state.profile?.name.orEmpty()), texts.helloNote)
    } else {
        val tabs =
            listOf(
                GENERAL to texts.tabGeneral,
                SPENDING to texts.expenses,
                COMPARISON to texts.tabComparison,
                HISTORY to texts.tabHistory,
            )
        PageHeader(
            texts.dashboard,
            texts.dashboardSubtitle,
            { PageTabs(state, Page.DASHBOARD, tabs) },
            { PeriodPills(state, period, ::show) },
        ) {
            if (!narrow) {
                PeriodSwitch(state, period, ::show)
                PrimaryButton(texts.newTransaction, { creating = true }, Modifier.testTag("new-transaction"))
            }
        }
        if (narrow) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PeriodSwitch(state, period, ::show, pillsInside = true)
            }
        }
    }
    Loaded(
        state,
        period,
        version,
        load = {
            val data = if (period is Period.Month) state.loadDashboard(period.month) else state.loadPeriod(period)
            Loading(period, data).also { starting = data.accounts.isEmpty() }
        },
    ) { (shown, data) ->
        when {
            data.accounts.isEmpty() -> FirstSteps(state)
            data is DashboardData && shown is Period.Month -> Overview(state, shown.month, data) { version++ }
            data is PeriodData -> PeriodOverview(state, shown, data)
        }
        if (creating) {
            TransactionDialog(state, null, data.accounts, data.categories) { changed ->
                creating = false
                if (changed) version++
            }
        }
    }
}

/** The [data] of [period]: while another one loads, this one stays in sight. */
private data class Loading(
    val period: Period,
    val data: Recordable,
)

private suspend fun AppState.loadDashboard(month: String): DashboardData =
    coroutineScope {
        val summary = async { api.monthlySummary(month) }
        val budgets = async { api.budgets(month) }
        val evolution = async { api.evolution(month) }
        val forecast = async { api.forecast() }
        val latest = async { api.transactions(TransactionFilterDto(month), MORE_LATEST) }
        val pending = async { api.transactions(TransactionFilterDto(status = "pending"), MAX_PENDING) }
        val accounts = async { api.accounts() }
        val categories = async { api.categories() }
        val comparison = async { api.comparison(month) }
        val proposals = async { api.proposals().size }
        DashboardData(
            summary.await(),
            budgets.await(),
            evolution.await(),
            forecast.await(),
            latest.await().items,
            pending.await().items.sortedBy { it.date },
            accounts.await(),
            categories.await(),
            comparison.await(),
            proposals.await(),
        )
    }

@Composable
private fun Overview(
    state: AppState,
    month: String,
    data: DashboardData,
    onChange: () -> Unit,
) {
    if (LocalNarrow.current) {
        val whole = Modifier.fillMaxWidth()
        MoneyPanel(state, month, data, whole)
        ProposalsNotice(state, data.proposals)
        PendingSummary(state, data.pending, onChange = onChange)
        SummaryCards(data.summary)
        Alerts(state, data.budgets)
        SpendingPanel(data.summary.spending, whole)
        BudgetsPanel(state, data.budgets, whole)
        ComparisonPanel(data.comparison, month, whole)
        BarsPanel(data.evolution, whole)
        LatestPanel(state, TransactionQuery(Period.Month(month)), data.latest.take(LATEST), whole)
        ForecastPanel(data.forecast, whole)
        return
    }
    when (state.tabs[Page.DASHBOARD]) {
        SPENDING -> {
            SideBySide(
                1f to { SpendingPanel(data.summary.spending, it) },
                1f to { BudgetsPanel(state, data.budgets, it) },
                fills = true,
            )
        }

        COMPARISON -> {
            ComparisonPanel(data.comparison, month, Modifier.fillsPage())
        }

        HISTORY -> {
            SideBySide(
                1f to { BarsPanel(data.evolution, it) },
                1f to { LatestPanel(state, TransactionQuery(Period.Month(month)), data.latest, it) },
                fills = true,
            )
        }

        else -> {
            General(state, month, data, onChange)
        }
    }
}

/** The net worth and what needs the user, all in sight in a window. */
@Composable
private fun General(
    state: AppState,
    month: String,
    data: DashboardData,
    onChange: () -> Unit,
) {
    Row(Modifier.fillsPage(420.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            MoneyPanel(state, month, data, Modifier.weight(1f))
            SummaryCards(data.summary)
        }
        StillPage(Modifier.width(290.dp).fillMaxHeight(), tag = "notices") {
            val alerts = data.budgets.any { it.tone() != Tone.GOOD }
            ProposalsNotice(state, data.proposals)
            PendingSummary(state, data.pending, if (alerts) 1 else SHOWN_PENDING, onChange)
            Alerts(state, data.budgets, if (data.proposals > 0) 1 else SHOWN_ALERTS)
            // The chart has it too.
            if (data.proposals == 0 &&
                (!alerts || data.pending.isEmpty())
            ) {
                ForecastPanel(data.forecast, Modifier.fillsPage(170.dp))
            }
        }
    }
}

/** What to do in an app that has nothing yet. */
@Composable
private fun FirstSteps(state: AppState) {
    val texts = LocalTexts.current
    Panel {
        Step(1, texts.stepAccount, texts.stepAccountNote) {
            PrimaryButton(texts.createAccount, { state.open(Page.ACCOUNTS) }, Modifier.testTag("go-accounts"))
        }
        Step(2, texts.stepImport, texts.stepImportNote) {
            SecondaryButton(texts.import, { state.open(Page.IMPORT) }, Modifier.testTag("go-import"))
        }
        Step(3, texts.stepBudget, texts.stepBudgetNote) {
            SecondaryButton(texts.createBudget, { state.open(Page.BUDGETS) }, Modifier.testTag("go-budgets"))
        }
    }
    Panel(title = texts.yourMoney) {
        HorizontalDivider(Modifier.padding(top = 90.dp), color = LocalPalette.current.track)
        Muted(texts.chartNote)
    }
}

@Composable
private fun Step(
    number: Int,
    title: String,
    note: String,
    button: @Composable () -> Unit,
) {
    ListRow(title, note, icon = { NumberDisc(number) }) { button() }
}

@Composable
private fun NumberDisc(number: Int) {
    Box(
        Modifier.size(44.dp).background(LocalPalette.current.control, CircleShape),
        contentAlignment = Alignment.Center,
    ) { CellText(number.toString(), weight = FontWeight.Bold, size = 16.sp) }
}

private enum class Range { YEAR, FORECAST }

/** The net worth at the end of the month in sight, and how it got there. */
@Composable
private fun MoneyPanel(
    state: AppState,
    month: String,
    data: DashboardData,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    val current = state.today.take(7)
    var range by remember { mutableStateOf(Range.YEAR) }
    val forecast = data.forecast
    val shown =
        if (range == Range.FORECAST && forecast != null) {
            forecast.history.filter { it.month < current }.map { it.month to it.balanceMinor } +
                (current to forecast.todayMinor)
        } else {
            // Before the first account there is nothing to draw.
            val used = data.evolution.dropWhile { it.netWorthMinor == 0L && it != data.evolution.last() }
            used.map { it.month to it.netWorthMinor }
        }

    fun dayOf(shownMonth: String): String =
        if (shownMonth == current) texts.today else formats.day(lastDayOf(shownMonth), state.today)
    val (atMonth, atMinor) = shown.last()
    // With funds, what they are worth changes too.
    val lastTwo = data.evolution.takeLast(2)
    val funds = lastTwo.last().fundsMinor
    val saved =
        if (funds == null) {
            data.summary.current.run { incomeMinor - expenseMinor }
        } else {
            lastTwo.last().netWorthMinor - lastTwo.first().netWorthMinor
        }
    val ranges: @Composable () -> Unit = {
        if (forecast != null) {
            Pills(
                listOf(Range.YEAR to texts.oneYear, Range.FORECAST to texts.outlook),
                range,
                { range = it },
                "range",
            )
        }
    }
    val phone = LocalNarrow.current
    Panel(modifier, texts.yourMoney, { if (!phone) ranges() }, spacing = 8.dp) {
        Column {
            Muted(dayOf(atMonth), size = 16.sp)
            Heading(
                formats.money(atMinor),
                Modifier.testTag("net-worth"),
                size = if (LocalNarrow.current) 38.sp else 46.sp,
            )
            Text(
                texts.inTheMonth(formats.money(saved, signed = true)),
                Modifier.testTag("month-change"),
                color = if (saved < 0) palette.danger else palette.positive,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        val ahead =
            forecast?.takeIf { range == Range.FORECAST }?.let {
                it.targetMinor to
                    monthsBetween(
                        current,
                        it.targetMonth,
                    )
            }
        val tall = Modifier.weight(1f)
        AreaChart(
            shown.map { it.second },
            palette.positive,
            "${texts.yourMoney}: " + shown.joinToString { "${dayOf(it.first)} ${formats.money(it.second)}" },
            Modifier.padding(top = 8.dp).then(if (phone) Modifier.height(200.dp) else tall),
            ahead,
        ) { index ->
            val (title, amountMinor) =
                shown.getOrNull(index)?.let { dayOf(it.first) to it.second }
                    ?: (formats.month(forecast!!.targetMonth) to forecast.targetMinor)
            val label = if (index < shown.size) texts.yourMoney else texts.outlook
            ChartTip(title, listOf(TipLine(label, formats.money(amountMinor), palette.positive)))
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Muted(dayOf(shown.first().first))
            Muted(ahead?.let { formats.month(forecast.targetMonth) } ?: dayOf(shown.last().first))
        }
        if (phone) ranges()
        if (funds != null) {
            if (range == Range.FORECAST) Muted(texts.forecastFundsNote, size = 13.sp)
            data.evolution.last().run { Breakdown(netWorthMinor, funds, fundsCostMinor ?: 0) }
        }
    }
}

/** What of the net worth is in the accounts and what in the funds. */
@Composable
fun Breakdown(
    netWorthMinor: Long,
    fundsMinor: Long,
    fundsCostMinor: Long,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val gain = fundsMinor - fundsCostMinor
    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = LocalPalette.current.track)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(
            Triple("in-accounts", texts.inAccounts, formats.money(netWorthMinor - fundsMinor)),
            Triple("in-funds", texts.inFunds, formats.money(fundsMinor)),
            Triple("unsold-gain", texts.unsoldGain, formats.money(gain, signed = true)),
        ).forEach { (tag, name, amount) ->
            Column(Modifier.weight(1f)) {
                Muted(name, size = if (LocalNarrow.current) 13.sp else 14.sp)
                Heading(
                    amount,
                    Modifier.testTag(tag),
                    size = if (LocalNarrow.current) 15.sp else 19.sp,
                    color = if (tag == "unsold-gain") gainColor(gain) else LocalPalette.current.text,
                )
            }
        }
    }
}

/** The transactions that have waited longest for the user, to settle them here, and the way to the rest. */
@Composable
private fun PendingSummary(
    state: AppState,
    pending: List<TransactionDto>,
    most: Int = SHOWN_PENDING,
    onChange: () -> Unit,
) {
    val texts = LocalTexts.current
    if (pending.isEmpty()) return
    val submission = rememberSubmission(state)
    val more: @Composable () -> Unit = {
        if (pending.size > most) {
            LinkButton(texts.seeAllOf(pending.size), { state.open(Page.RECURRING) }, "all-pending")
        }
    }
    Panel(title = texts.waiting, action = more) {
        submission.failure?.let { ErrorBanner(texts.error(it)) }
        pending.take(most).forEach { PendingCard(state, it, submission, onChange) }
    }
}

/** Only if there are some: the way to what assistants want to change. */
@Composable
private fun ProposalsNotice(
    state: AppState,
    count: Int,
) {
    if (count == 0) return
    val text = LocalTexts.current.proposalsWaiting(count)
    Panel {
        LinkButton(
            text,
            {
                state.tabs[Page.PROFILE] = ASSISTANTS
                state.open(Page.PROFILE)
            },
            "all-proposals",
        )
    }
}

/** The budgets nearest to their limit or furthest over it, and the way to the rest. */
@Composable
private fun Alerts(
    state: AppState,
    budgets: List<BudgetDto>,
    most: Int = SHOWN_ALERTS,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val alerts = budgets.filter { it.tone() != Tone.GOOD }.sortedByDescending { it.percentage }
    if (alerts.isEmpty()) return
    val more: @Composable () -> Unit = {
        if (alerts.size > most) {
            LinkButton(texts.seeAllOf(alerts.size), { state.open(Page.BUDGETS) }, "all-alerts")
        }
    }
    Panel(title = texts.alerts, action = more, spacing = 4.dp) {
        alerts.take(most).forEach { budget ->
            val name = budget.category.name
            val over = budget.spentMinor - budget.limitMinor
            val what = if (over > 0) texts.exceededBy(formats.money(over)) else texts.reached(budget.percentage)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(FieldShape)
                    .clickable(role = Role.Button) { state.open(Page.BUDGETS) }
                    .testTag("alert-$name")
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(10.dp).background(budget.tone().color(), CircleShape))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(name) }
                        // The amount and its currency stay in the same line.
                        append(" " + what.replace(BEFORE_SYMBOL, "\u00A0"))
                    },
                    Modifier.weight(1f),
                    color = LocalPalette.current.text,
                    fontSize = 15.sp,
                )
                Chevron()
            }
        }
    }
}

@Composable
private fun ForecastPanel(
    forecast: ForecastDto?,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    Panel(modifier, forecast?.let { texts.endOfYear(it.targetMonth.take(4)) } ?: texts.outlook, spacing = 8.dp) {
        if (forecast == null) {
            Muted(texts.noForecast, Modifier.testTag("no-forecast"))
        } else {
            val target = texts.about(formats.roughMoney(forecast.targetMinor))
            Heading(target, Modifier.testTag("forecast"), size = 25.sp)
            val monthly = formats.roughMoney(forecast.monthlySavingMinor.absoluteValue)
            Muted(if (forecast.monthlySavingMinor < 0) texts.spendingPace(monthly) else texts.savingPace(monthly))
        }
    }
}

@Composable
private fun SummaryCards(summary: MonthlySummaryDto) {
    val texts = LocalTexts.current
    val before =
        texts.inSentence(
            texts.monthNames[
                summary.previous.month
                    .takeLast(2)
                    .toInt() - 1,
            ],
        )
    summary.run {
        SummaryCards(current.incomeMinor, current.expenseMinor, previous.incomeMinor, previous.expenseMinor, before)
    }
}

/** Against what there was [before], unless that is null. */
@Composable
fun SummaryCards(
    incomeMinor: Long,
    expenseMinor: Long,
    previousIncomeMinor: Long?,
    previousExpenseMinor: Long?,
    before: String,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    val balance = incomeMinor - expenseMinor
    val rate =
        when {
            incomeMinor == 0L && expenseMinor == 0L -> texts.noMovement
            balance < 0 -> texts.overspent
            else -> texts.savingsRate((balance * 100 / incomeMinor).toInt())
        }
    val income = previousIncomeMinor?.let { texts.change(incomeMinor, it, before) }
    val expense = previousExpenseMinor?.let { texts.change(expenseMinor, it, before) }
    val narrow = LocalNarrow.current
    val amounts: Array<Pair<Float, @Composable (Modifier) -> Unit>> =
        arrayOf(
            1f to {
                SummaryCard(texts.incomes, incomeMinor, income, "income", Glyph.DOWN, it, palette.positive)
            },
            1f to { SummaryCard(texts.expenses, expenseMinor, expense, "expense", Glyph.UP, it) },
        )
    val rest: Pair<Float, @Composable (Modifier) -> Unit> =
        1f to { SummaryCard(texts.balance, balance, rate, "balance", Glyph.TREND, it) }
    if (narrow) {
        SideBySide(*amounts, sameHeight = true, stacks = false)
        rest.second(Modifier.fillMaxWidth())
    } else {
        SideBySide(*amounts, rest, sameHeight = true)
    }
}

/** `+4 % frente a noviembre`. */
private fun Texts.change(
    current: Long,
    previous: Long,
    before: String,
): String {
    if (previous == 0L) return nothingBefore(before)
    val change = ((current - previous) * 100.0 / previous).roundToInt()
    if (change == 0) return sameAs(before)
    return comparedTo((if (change > 0) "+" else "−") + percent(change.absoluteValue), before)
}

@Composable
private fun SummaryCard(
    title: String,
    amountMinor: Long,
    note: String?,
    tag: String,
    glyph: Glyph,
    modifier: Modifier,
    color: Color? = null,
) {
    Panel(modifier, spacing = if (LocalNarrow.current) 14.dp else 8.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Disc(glyph, color, 40.dp)
            CellText(title, color = LocalPalette.current.textMuted, weight = FontWeight.SemiBold, size = 16.sp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Heading(
                LocalFormats.current.money(amountMinor),
                Modifier.testTag("summary-$tag"),
                size = if (LocalNarrow.current) 21.sp else 26.sp,
                color = color ?: LocalPalette.current.text,
            )
            note?.let { Muted(it) }
        }
    }
}

/** A part of the spending of the month: a category, or the smallest ones together. */
private class Slice(
    val name: String,
    val amountMinor: Long,
    val color: Color,
    val category: CategoryDto?,
)

@Composable
private fun slicesOf(spending: List<CategorySpendingDto>): List<Slice> {
    val palette = LocalPalette.current
    val shown = if (spending.size > MAX_SLICES) spending.take(MAX_SLICES - 1) else spending
    val rest = spending.drop(shown.size).sumOf { it.amountMinor }
    return shown.map {
        Slice(it.category.name, it.amountMinor, categoryColor(it.category.color, palette), it.category)
    } + listOfNotNull(Slice(LocalTexts.current.others, rest, palette.textMuted, null).takeIf { rest > 0 })
}

@Composable
fun SpendingPanel(
    spending: List<CategorySpendingDto>,
    modifier: Modifier,
    monthly: (Long) -> Long? = { null },
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    Panel(modifier, texts.spendingByCategory) {
        if (spending.isEmpty()) {
            Muted(texts.noSpending, Modifier.testTag("no-spending"))
            return@Panel
        }
        val slices = slicesOf(spending)
        val total = spending.sumOf { it.amountMinor }
        val ring: @Composable (Modifier) -> Unit = {
            Box(it, contentAlignment = Alignment.Center) {
                Donut(
                    slices.map { DonutSlice(it.color, it.amountMinor) },
                    "${texts.spendingByCategory}: " +
                        slices.joinToString { "${it.name} ${formats.money(it.amountMinor)}" },
                    Modifier.widthIn(max = if (LocalNarrow.current) 180.dp else 220.dp).fillMaxWidth().aspectRatio(1f),
                ) { index ->
                    val slice = slices[index]
                    val share = texts.percent((slice.amountMinor * 100f / total).roundToInt())
                    ChartTip(slice.name, listOf(TipLine(share, formats.money(slice.amountMinor), slice.color)))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CellText(formats.roughMoney(total), weight = FontWeight.Bold, size = 18.sp, lines = 1)
                    Muted(texts.spentInTotal)
                }
            }
        }
        val legend: @Composable (Modifier) -> Unit = {
            Column(it) { slices.forEach { slice -> SliceRow(slice, total, monthly(slice.amountMinor)) } }
        }
        if (LocalNarrow.current) {
            ring(Modifier.fillMaxWidth())
            legend(Modifier)
        } else {
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                ring(Modifier.weight(0.34f))
                legend(Modifier.weight(0.66f))
            }
        }
    }
}

@Composable
private fun SliceRow(
    slice: Slice,
    total: Long,
    monthlyMinor: Long?,
) {
    val share = slice.amountMinor.toFloat() / total
    val percentage = LocalTexts.current.percent((share * 100).roundToInt())
    Row(
        Modifier.testTag("spending-${slice.name}").semantics(mergeDescendants = true) {}.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (slice.category == null) Disc(Glyph.DOTS, size = 40.dp) else CategoryDisc(slice.category, 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CellText(slice.name, Modifier.weight(1f), weight = FontWeight.SemiBold, lines = 1, size = 16.sp)
                monthlyMinor?.let { Muted(LocalTexts.current.perMonth(LocalFormats.current.money(it)), size = 13.sp) }
                RowAmount(LocalFormats.current.money(slice.amountMinor))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShareBar(share, slice.color, Modifier.weight(1f))
                // As wide in every row, so the bars can be compared.
                Box(Modifier.width(38.dp), contentAlignment = Alignment.CenterEnd) { Muted(percentage, size = 13.sp) }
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
    Panel(
        modifier,
        texts.budgets,
        { LinkButton(texts.manageBudgets, { state.open(Page.BUDGETS) }, "go-budgets") },
        spacing = 18.dp,
        scrolls = true,
    ) {
        if (budgets.isEmpty()) Muted(texts.noBudgetsYet)
        val shown = if (LocalNarrow.current) LATEST else budgets.size
        budgets.sortedByDescending { it.percentage }.take(shown).forEach { BudgetRow(it) }
    }
}

@Composable
private fun BarsPanel(
    evolution: List<EvolutionMonthDto>,
    modifier: Modifier,
) {
    val formats = LocalFormats.current
    val bars =
        evolution.takeLast(BAR_MONTHS).map {
            Bars(formats.monthName(it.month), formats.month(it.month), it.incomeMinor, it.expenseMinor)
        }
    BarsPanel(bars, LocalTexts.current.balanceOfYear, evolution.last().savedMinor, modifier)
}

/** What came in and went out in a month or in a year. */
class Bars(
    val short: String,
    val name: String,
    val incomeMinor: Long,
    val expenseMinor: Long,
)

@Composable
fun BarsPanel(
    shown: List<Bars>,
    totalName: String,
    savedMinor: Long,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    val legend: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(palette.positive, texts.incomes)
            Legend(palette.text, texts.expenses)
        }
    }
    val narrow = LocalNarrow.current
    Panel(modifier, texts.incomeAndExpenses, { if (!narrow) legend() }) {
        if (narrow) legend()
        BarChart(
            shown.map { BarGroup(it.short, it.incomeMinor, it.expenseMinor) },
            palette.positive,
            palette.text,
            "${texts.incomeAndExpenses}: " +
                shown.joinToString {
                    "${it.name} +${formats.money(it.incomeMinor)} −${formats.money(it.expenseMinor)}"
                },
            if (narrow) Modifier else Modifier.weight(1f),
        ) { index ->
            val bars = shown[index]
            val left = bars.incomeMinor - bars.expenseMinor
            ChartTip(
                bars.name,
                listOf(
                    TipLine(texts.incomes, formats.money(bars.incomeMinor), palette.positive),
                    TipLine(texts.expenses, formats.money(bars.expenseMinor), palette.text),
                    TipLine(texts.difference, formats.money(left, signed = true), color = gainColor(left)),
                ),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Muted(totalName)
            CellText(
                formats.money(savedMinor, signed = true),
                Modifier.testTag("evolution-saved"),
                weight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun Legend(
    color: Color,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Muted(text)
    }
}

@Composable
fun LatestPanel(
    state: AppState,
    query: TransactionQuery,
    latest: List<TransactionDto>,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    Panel(
        modifier,
        texts.latestTransactions,
        { LinkButton(texts.seeAll, { state.goTo(query.toPath()) }, "see-all") },
        spacing = 4.dp,
        scrolls = true,
    ) {
        if (latest.isEmpty()) Muted(texts.noMovement)
        latest.forEach { TransactionRow(it, "${formats.day(it.date, state.today)} · ${it.place(short = true)}") }
    }
}
