package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionPageDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.i18n.plusMonths
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.Badge
import com.budgetbuddy.frontend.ui.CategoryDisc
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.MarkDisc
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.RoundButton
import com.budgetbuddy.frontend.ui.RowAction
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.ScrollArea
import com.budgetbuddy.frontend.ui.SearchField
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.SelectLook
import com.budgetbuddy.frontend.ui.Tone
import com.budgetbuddy.frontend.ui.fillsPage
import com.budgetbuddy.frontend.ui.rememberSubmission

private const val PAGE_SIZE = 25
private const val TYPING_PAUSE_MS = 350L

private class TransactionsData(
    val accounts: List<AccountDto>,
    val categories: List<CategoryDto>,
    val page: TransactionPageDto,
)

@Composable
fun TransactionsScreen(state: AppState) {
    val texts = LocalTexts.current
    val query = TransactionQuery.of(state.location, state.today.take(7))
    var version by remember { mutableIntStateOf(0) }
    var searching by remember { mutableStateOf(query.text != null) }
    var creating by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf<TransactionDto?>(null) }
    val selection = remember { Selection() }
    var totals by remember { mutableStateOf<TransactionPageDto?>(null) }

    fun close(changed: Boolean) {
        creating = false
        edited = null
        if (changed) version++
    }
    val formats = LocalFormats.current
    val subtitle =
        totals?.let {
            texts.transactionTotals(it.total, formats.money(it.incomeMinor), formats.money(it.expenseMinor))
        }
    PageHeader(texts.transactions, subtitle.orEmpty()) {
        if (LocalNarrow.current) {
            RoundButton(Glyph.SEARCH, texts.search, "search", { searching = !searching })
        } else {
            ExportButton(state, query)
            SelectButton(selection)
            PrimaryButton(texts.newTransaction, { creating = true }, Modifier.testTag("new-transaction"))
        }
    }
    Loaded(
        state,
        query,
        version,
        load = {
            coroutineScope {
                val accounts = async { state.api.accounts() }
                val categories = async { state.api.categories() }
                val page = async { state.api.transactions(query.toFilter(), PAGE_SIZE, query.page * PAGE_SIZE) }
                TransactionsData(accounts.await(), categories.await(), page.await().also { totals = it })
            }
        },
    ) { data ->
        Filters(state, query, data, searching, selection)
        if (selection.active) SelectionBar(state, selection, data.categories) { version++ }
        Panel(Modifier.fillsPage(), spacing = 4.dp) {
            if (data.page.items.isEmpty()) {
                val missing = data.accounts.isEmpty() || data.categories.isEmpty()
                EmptyState(
                    texts.noTransactions,
                    if (missing) texts.needAccountAndCategory else texts.noTransactionsNote,
                ) {
                    if (data.accounts.isEmpty()) {
                        LinkButton(texts.newAccount, { state.open(Page.ACCOUNTS) }, "go-accounts")
                    } else if (data.categories.isEmpty()) {
                        LinkButton(texts.newCategory, { state.open(Page.CATEGORIES) }, "go-categories")
                    }
                }
            } else {
                if (selection.active) {
                    Muted(texts.selectNote)
                    LinkButton(texts.selectPage, { selection.addAll(data.page.items) }, "select-page")
                }
                val days: @Composable () -> Unit = {
                    Days(state.today, data.page, selection) {
                        // An order is changed where its fund is.
                        if (it.kind == BUY || it.kind == SELL) state.open(Page.INVESTMENTS) else edited = it
                    }
                }
                if (LocalNarrow.current) {
                    days()
                } else {
                    // Each page of the list starts at its top.
                    key(query) { ScrollArea(Modifier.weight(1f), 4.dp) { days() } }
                }
                if (data.page.total > PAGE_SIZE) Footer(state, query, data.page)
            }
        }
        if (creating) {
            TransactionDialog(state, null, data.accounts, data.categories, onClose = ::close)
        }
        edited?.let { TransactionDialog(state, it, data.accounts, data.categories, onClose = ::close) }
    }
}

@Composable
private fun Filters(
    state: AppState,
    query: TransactionQuery,
    data: TransactionsData,
    searching: Boolean,
    selection: Selection,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var typed by remember { mutableStateOf(query.text.orEmpty()) }

    fun show(changed: TransactionQuery) = state.goTo(changed.copy(page = 0).toPath())
    // Searches when the user stops typing.
    LaunchedEffect(typed) {
        delay(TYPING_PAUSE_MS)
        val text = typed.trim().ifEmpty { null }
        when {
            text == query.text -> {}

            // Whoever searches does not know the month: it looks in all of them, and then goes back to this one.
            query.text == null -> {
                show(query.copy(text = text, month = null))
            }

            text == null -> {
                show(query.copy(text = null, month = query.month ?: state.today.take(7)))
            }

            else -> {
                show(query.copy(text = text))
            }
        }
    }
    val current = state.today.take(7)
    val months =
        (
            listOfNotNull(
                query.month,
            ) + (1 downTo -24).map { plusMonths(current, it) }
        ).distinct().sortedDescending()
    val search: @Composable (Modifier) -> Unit = {
        SearchField(texts.searchEverywhere, typed, { typed = it }, "filter-text", it)
    }
    val choices: @Composable () -> Unit = {
        SelectField(
            texts.month,
            listOf<Pair<String?, String>>(null to texts.allMonths) + months.map { it to formats.month(it) },
            query.month,
            { show(query.copy(month = it)) },
            "filter-month",
            look = SelectLook.PILL,
        )
        SelectField(
            texts.category,
            listOf<Pair<String?, String>>(null to texts.all) + data.categories.map { it.id to it.name },
            query.categoryId,
            { show(query.copy(categoryId = it)) },
            "filter-category",
            look = SelectLook.PILL,
        )
        SelectField(
            texts.account,
            listOf<Pair<String?, String>>(null to texts.all) + data.accounts.map { it.id to it.name },
            query.accountId,
            { show(query.copy(accountId = it)) },
            "filter-account",
            look = SelectLook.PILL,
        )
        SelectField(
            texts.type,
            listOf(
                null to texts.all,
                EXPENSE to texts.expenses,
                INCOME to texts.incomes,
                TRANSFER to texts.transfers,
            ),
            query.kind,
            { show(query.copy(kind = it)) },
            "filter-type",
            look = SelectLook.PILL,
        )
        if (query != TransactionQuery(month = current, page = query.page)) {
            LinkButton(
                texts.clearFilters,
                {
                    typed = ""
                    state.goTo(TransactionQuery(current).toPath())
                },
                "clear-filters",
                Modifier.padding(vertical = 8.dp),
            )
        }
    }
    if (LocalNarrow.current) {
        if (searching) search(Modifier.fillMaxWidth())
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            choices()
            SelectButton(selection)
            ExportButton(state, query)
        }
    } else {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            search(Modifier.weight(1f).widthIn(min = 200.dp))
            choices()
        }
    }
}

/** The transactions under the day of each one, with what the day adds up to. */
@Composable
private fun Days(
    today: String,
    page: TransactionPageDto,
    selection: Selection,
    onEdit: (TransactionDto) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val totals = page.days.associate { it.date to it.netMinor }
    page.items.groupBy { it.date }.entries.forEachIndexed { index, (date, items) ->
        Row(Modifier.fillMaxWidth().padding(top = if (index == 0) 0.dp else 14.dp)) {
            Muted(formats.day(date, today), Modifier.weight(1f).semantics { heading() })
            // Zero is a day that only has transfers, orders or what is not paid yet.
            totals[date]?.takeIf { it != 0L }?.let {
                Muted(
                    formats.money(it, signed = true),
                    Modifier.testTag("day-$date"),
                )
            }
        }
        items.forEach { item ->
            if (selection.active) {
                val action =
                    RowAction("mark-${item.description}", "${texts.select} ${item.description}") {
                        selection.toggle(item)
                    }
                val marked = item.id in selection.items
                TransactionRow(item, item.place(), action.takeIf { selection.accepts(item) }, marked)
            } else {
                val action = RowAction("edit-${item.description}", "${texts.edit} ${item.description}") { onEdit(item) }
                TransactionRow(item, item.place(), action)
            }
        }
    }
}

/** Where the money comes from or goes to: `Ocio · Banco`, `Banco → Ahorro` or `Compra · Cuenta de inversión`. */
@Composable
fun TransactionDto.place(short: Boolean = false): String {
    val texts = LocalTexts.current
    if (kind == BUY) return "${texts.purchase} · $accountName"
    if (kind == SELL) return "${texts.sale} · $accountName"
    val category = category ?: return listOfNotNull(accountName, toAccountName).joinToString(" → ")
    return if (short) category.name else "${category.name} · $accountName"
}

/** [marked] is null unless the user is marking several transactions. */
@Composable
fun TransactionRow(
    item: TransactionDto,
    subtitle: String,
    action: RowAction? = null,
    marked: Boolean? = null,
) {
    val texts = LocalTexts.current
    val badge =
        when {
            item.status == "pending" -> texts.pending to Tone.WARNING
            item.isPart -> texts.partOfPurchase to Tone.NEUTRAL
            item.origin == "recurring" -> texts.fromRecurrence to Tone.NEUTRAL
            else -> null
        }
    ListRow(
        item.description.ifEmpty { item.category?.name ?: texts.transfer },
        subtitle,
        if (marked == null) Modifier else Modifier.semantics { selected = marked },
        action = action,
        icon = {
            if (marked == null) {
                when (item.kind) {
                    BUY -> Disc(Glyph.DOWN)
                    SELL -> Disc(Glyph.UP)
                    else -> CategoryDisc(item.category)
                }
            } else if (action != null) {
                MarkDisc(marked)
            } else {
                // As wide as the mark of the others, to be in line with them.
                Spacer(Modifier.size(44.dp))
            }
        },
        muted = marked != null && action == null,
        badge = { badge?.let { (text, tone) -> Badge(text, tone) } },
    ) { Amount(item) }
}

@Composable
private fun SelectButton(selection: Selection) {
    if (selection.active) return
    SecondaryButton(LocalTexts.current.select, selection::start, Modifier.testTag("select"))
}

@Composable
private fun ExportButton(
    state: AppState,
    query: TransactionQuery,
) {
    val submission = rememberSubmission(state)
    submission.failure?.let { Muted(LocalTexts.current.error(it)) }
    SecondaryButton(
        LocalTexts.current.exportCsv,
        { submission.run { state.saveFile("budget-buddy.csv", state.api.exportTransactions(query.toFilter())) } },
        Modifier.testTag("export"),
        enabled = !submission.running,
    )
}

/** Amount with its sign: income adds, expense subtracts, and transfers and orders of funds only move. What is not paid is muted. */
@Composable
fun Amount(item: TransactionDto) {
    val palette = LocalPalette.current
    val formats = LocalFormats.current
    RowAmount(
        when (item.kind) {
            INCOME -> formats.money(item.amountMinor, signed = true)
            EXPENSE, BUY -> formats.money(-item.amountMinor)
            SELL -> formats.money(item.amountMinor, signed = true)
            else -> formats.money(item.amountMinor)
        },
        when {
            item.category == null || item.status == "pending" -> palette.textMuted
            item.kind == INCOME -> palette.positive
            else -> palette.text
        },
    )
}

@Composable
private fun Footer(
    state: AppState,
    query: TransactionQuery,
    page: TransactionPageDto,
) {
    val texts = LocalTexts.current
    val first = query.page * PAGE_SIZE
    Row(
        Modifier.padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Muted(
            texts.shownOf("${first + 1}–${first + page.items.size}", page.total),
            Modifier.weight(1f).testTag("shown"),
        )
        SecondaryButton(
            texts.previous,
            { state.goTo(query.copy(page = query.page - 1).toPath()) },
            Modifier.testTag("previous-page"),
            enabled = query.page > 0,
        )
        SecondaryButton(
            texts.next,
            { state.goTo(query.copy(page = query.page + 1).toPath()) },
            Modifier.testTag("next-page"),
            enabled = first + page.items.size < page.total,
        )
    }
}
