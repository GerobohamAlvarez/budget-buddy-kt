package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.DataTable
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.TableColumn
import com.budgetbuddy.frontend.ui.Tone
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
    var creating by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf<TransactionDto?>(null) }

    fun close(changed: Boolean) {
        creating = false
        edited = null
        if (changed) version++
    }
    PageHeader(texts.transactions, texts.transactionsSubtitle) {
        ExportButton(state, query)
        PrimaryButton("+ ${texts.newTransaction}", { creating = true }, Modifier.testTag("new-transaction"))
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
                TransactionsData(accounts.await(), categories.await(), page.await())
            }
        },
    ) { data ->
        Filters(state, query, data)
        Panel(padding = 0.dp) {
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
                TransactionTable(data.page.items) { edited = it }
                Footer(state, query, data.page)
            }
        }
        if (creating) {
            TransactionDialog(state, null, data.accounts, data.categories, ::close)
        }
        edited?.let { TransactionDialog(state, it, data.accounts, data.categories, ::close) }
    }
}

@Composable
private fun Filters(
    state: AppState,
    query: TransactionQuery,
    data: TransactionsData,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var typed by remember { mutableStateOf(query.text.orEmpty()) }

    fun show(changed: TransactionQuery) = state.goTo(changed.copy(page = 0).toPath())
    // Searches when the user stops typing.
    LaunchedEffect(typed) {
        delay(TYPING_PAUSE_MS)
        val text = typed.trim().ifEmpty { null }
        if (text != query.text) show(query.copy(text = text))
    }
    val current = state.today.take(7)
    val months =
        (
            listOfNotNull(
                query.month,
            ) + (1 downTo -24).map { plusMonths(current, it) }
        ).distinct().sortedDescending()
    Panel(padding = 16.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabeledField(
                texts.search,
                typed,
                { typed = it },
                "filter-text",
                Modifier.weight(1.2f),
                placeholder = texts.description,
            )
            SelectField(
                texts.month,
                listOf<Pair<String?, String>>(null to texts.allMonths) + months.map { it to formats.month(it) },
                query.month,
                { show(query.copy(month = it)) },
                "filter-month",
                Modifier.weight(1f),
            )
            SelectField(
                texts.category,
                listOf<Pair<String?, String>>(null to texts.all) + data.categories.map { it.id to it.name },
                query.categoryId,
                { show(query.copy(categoryId = it)) },
                "filter-category",
                Modifier.weight(1f),
            )
            SelectField(
                texts.account,
                listOf<Pair<String?, String>>(null to texts.all) + data.accounts.map { it.id to it.name },
                query.accountId,
                { show(query.copy(accountId = it)) },
                "filter-account",
                Modifier.weight(1f),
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
                Modifier.weight(1f),
            )
        }
        if (query != TransactionQuery(month = current, page = query.page)) {
            LinkButton(
                texts.clearFilters,
                {
                    typed = ""
                    state.goTo(TransactionQuery(current).toPath())
                },
                "clear-filters",
            )
        }
    }
}

@Composable
fun TransactionTable(
    items: List<TransactionDto>,
    onEdit: ((TransactionDto) -> Unit)? = null,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    val columns =
        listOf(
            TableColumn(texts.date, 1.35f),
            TableColumn(texts.description, 2.9f),
            TableColumn(texts.category, 1.5f),
            TableColumn(texts.account, 1.5f),
            TableColumn(texts.amount, 1.5f, alignEnd = true),
        ) + listOfNotNull(onEdit?.let { TableColumn("", 1f, alignEnd = true) })
    DataTable(columns, items, { "transaction-${it.description}" }) { item, column ->
        when (column) {
            0 -> {
                CellText(formats.date(item.date), lines = 1)
            }

            1 -> {
                Description(item)
            }

            2 -> {
                CellText(item.category?.name ?: texts.transfer)
            }

            3 -> {
                CellText(listOfNotNull(item.accountName, item.toAccountName).joinToString(" → "))
            }

            4 -> {
                Amount(item)
            }

            else -> {
                LinkButton(
                    texts.edit,
                    { onEdit?.invoke(item) },
                    "edit-${item.description}",
                    description = "${texts.edit} ${item.description}",
                )
            }
        }
    }
}

/** The description, and how the transaction got here if nobody typed it. */
@Composable
private fun Description(item: TransactionDto) {
    val texts = LocalTexts.current
    val badges =
        listOfNotNull(
            (texts.pending to Tone.WARNING).takeIf { item.status == "pending" },
            (texts.fromRecurrence to Tone.NEUTRAL).takeIf { item.origin == "recurring" },
            (texts.imported to Tone.NEUTRAL).takeIf { item.origin == "imported" },
        )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CellText(item.description.ifEmpty { item.category?.name ?: texts.transfer })
        if (badges.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                badges.forEach { (text, tone) -> Badge(text, tone) }
            }
        }
    }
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

/** Amount with its sign: income adds, expense subtracts and a transfer only moves. */
@Composable
fun Amount(item: TransactionDto) {
    val palette = LocalPalette.current
    val formats = LocalFormats.current
    CellText(
        when (item.kind) {
            INCOME -> formats.money(item.amountMinor, signed = true)
            EXPENSE -> formats.money(-item.amountMinor)
            else -> formats.money(item.amountMinor)
        },
        color =
            when (item.kind) {
                INCOME -> palette.accent
                EXPENSE -> palette.expense
                else -> palette.textMuted
            },
        weight = FontWeight.SemiBold,
        lines = 1,
    )
}

@Composable
private fun Footer(
    state: AppState,
    query: TransactionQuery,
    page: TransactionPageDto,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val first = query.page * PAGE_SIZE
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Muted(
            texts.transactionTotals(
                "${first + 1}–${first + page.items.size}",
                page.total,
                formats.money(page.incomeMinor),
                formats.money(page.expenseMinor),
            ),
            Modifier.weight(1f).testTag("totals"),
        )
        if (page.total > PAGE_SIZE) {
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
}
