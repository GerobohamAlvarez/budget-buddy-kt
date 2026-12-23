package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.ApiException
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.RuleRequest
import com.budgetbuddy.api.StatementPreviewDto
import com.budgetbuddy.api.StatementRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.PickedFile
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.Badge
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.CheckRow
import com.budgetbuddy.frontend.ui.DataTable
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.ErrorBanner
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

private const val ROWS_PER_PAGE = 50
private val DATE_FORMATS = listOf("dd/MM/yyyy", "MM/dd/yyyy", "yyyy-MM-dd")

private class ImportOptions(
    val accounts: List<AccountDto>,
    val categories: List<CategoryDto>,
)

@Composable
fun ImportScreen(state: AppState) {
    val texts = LocalTexts.current
    var showsRules by remember { mutableStateOf(false) }
    PageHeader(texts.importTitle, texts.importSubtitle) {
        SecondaryButton(texts.rules, { showsRules = true }, Modifier.testTag("rules"))
    }
    Loaded(
        state,
        load = {
            coroutineScope {
                val accounts = async { state.api.accounts() }
                val categories = async { state.api.categories() }
                ImportOptions(accounts.await().filter { !it.archived }, categories.await())
            }
        },
    ) { options ->
        if (options.accounts.isEmpty()) {
            Panel {
                EmptyState(texts.importNeedsAccount, texts.noAccountsNote) {
                    LinkButton(texts.newAccount, { state.open(Page.ACCOUNTS) }, "go-accounts")
                }
            }
        } else {
            Statement(state, options)
        }
        if (showsRules) RulesDialog(state, options.categories) { showsRules = false }
    }
}

@Composable
private fun Statement(
    state: AppState,
    options: ImportOptions,
) {
    val texts = LocalTexts.current
    var accountId by remember { mutableStateOf(options.accounts.first().id) }
    var file by remember { mutableStateOf<PickedFile?>(null) }
    var preview by remember { mutableStateOf<StatementPreviewDto?>(null) }
    var draft by remember { mutableStateOf(ImportDraft(emptyList())) }
    var imported by remember { mutableStateOf<Int?>(null) }
    val submission = rememberSubmission(state)

    suspend fun read(request: StatementRequest) {
        val read = state.api.previewStatement(request)
        preview = read
        draft = ImportDraft.of(read.rows)
        imported = null
    }

    fun start(
        picked: PickedFile,
        account: String,
    ) {
        file = picked
        accountId = account
        preview = null
        submission.run { read(state.rememberedColumns(account, picked)) }
    }

    fun map(changed: StatementPreviewDto) {
        val picked = file ?: return
        submission.run {
            read(
                StatementRequest(
                    accountId,
                    picked.contentBase64,
                    changed.dateColumn,
                    changed.descriptionColumn,
                    changed.amountColumn,
                    changed.dateFormat,
                ),
            )
        }
    }

    fun import(createRules: Boolean) {
        val request = draft.toRequest(accountId)
        val rules = if (createRules) draft.newRules() else emptyList()
        submission.run {
            state.api.importTransactions(request)
            preview?.let { state.rememberColumns(accountId, it) }
            imported = request.rows.size
            preview = null
            file = null
            // Last, so a rule that fails cannot make anyone import the same rows again.
            rules.forEach { state.createRuleIfNew(it) }
        }
    }
    imported?.let { count ->
        Panel(Modifier.fillMaxWidth().testTag("import-done")) {
            Text(texts.importDone(count), color = LocalPalette.current.text, fontSize = 15.sp)
            LinkButton(
                texts.seeTransactions,
                { state.goTo(TransactionQuery(month = null, accountId = accountId, origin = "imported").toPath()) },
                "see-imported",
            )
        }
    }
    submission.failure?.let { ErrorBanner(texts.error(it)) }
    Panel(Modifier.fillMaxWidth(), texts.stepFile) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            SelectField(
                texts.account,
                options.accounts.map { it.id to it.name },
                accountId,
                { account -> file?.let { start(it, account) } ?: run { accountId = account } },
                "import-account",
                Modifier.width(280.dp),
            )
            SecondaryButton(
                if (file == null) texts.chooseFile else texts.otherFile,
                {
                    submission.run {
                        state.pickFile()?.let { picked ->
                            file = picked
                            preview = null
                            read(state.rememberedColumns(accountId, picked))
                        }
                    }
                },
                Modifier.testTag("choose-file").padding(bottom = 6.dp),
                enabled = !submission.running,
            )
            Muted(file?.name ?: texts.fileNote, Modifier.weight(1f).padding(bottom = 16.dp).testTag("file-name"))
        }
    }
    preview?.let { current ->
        ColumnsPanel(current, ::map)
        if (draft.rows.isNotEmpty()) {
            ReviewPanel(draft, options.categories, submission.running, { draft = it }, ::import)
        }
    }
}

/** With the columns that the user chose the last time for this account, if there are any. */
private fun AppState.rememberedColumns(
    accountId: String,
    file: PickedFile,
): StatementRequest {
    val saved = recall("columns.$accountId")?.split('|').orEmpty()
    val columns = saved.take(3).mapNotNull { it.toIntOrNull() }
    if (saved.size != 4 || columns.size != 3) return StatementRequest(accountId, file.contentBase64)
    return StatementRequest(accountId, file.contentBase64, columns[0], columns[1], columns[2], saved[3])
}

private fun AppState.rememberColumns(
    accountId: String,
    preview: StatementPreviewDto,
) = keep(
    "columns.$accountId",
    preview.run { "$dateColumn|$descriptionColumn|$amountColumn|$dateFormat" },
)

private suspend fun AppState.createRuleIfNew(rule: RuleRequest) {
    try {
        api.createRule(rule)
    } catch (failure: ApiException) {
        if (failure.code != ErrorCodes.RULE_TEXT_TAKEN) throw failure
    }
}

@Composable
private fun ColumnsPanel(
    preview: StatementPreviewDto,
    onChange: (StatementPreviewDto) -> Unit,
) {
    val texts = LocalTexts.current
    val columns =
        listOf<Pair<Int?, String>>(null to texts.notChosen) +
            preview.columns.mapIndexed { index, name -> index to name.ifBlank { texts.columnName(index + 1) } }
    Panel(Modifier.fillMaxWidth(), texts.stepColumns) {
        val complete = listOf(preview.dateColumn, preview.descriptionColumn, preview.amountColumn).all { it != null }
        Muted(if (complete) texts.columnNote else texts.chooseColumns)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val field = Modifier.weight(1f)
            SelectField(
                texts.date,
                columns,
                preview.dateColumn,
                { onChange(preview.copy(dateColumn = it)) },
                "column-date",
                field,
            )
            SelectField(
                texts.description,
                columns,
                preview.descriptionColumn,
                { onChange(preview.copy(descriptionColumn = it)) },
                "column-description",
                field,
            )
            SelectField(
                texts.amount,
                columns,
                preview.amountColumn,
                { onChange(preview.copy(amountColumn = it)) },
                "column-amount",
                field,
            )
            SelectField(
                texts.dateFormat,
                DATE_FORMATS.zip(listOf(texts.dayMonthYear, texts.monthDayYear, texts.yearMonthDay)),
                preview.dateFormat,
                { onChange(preview.copy(dateFormat = it)) },
                "column-format",
                field,
            )
        }
    }
}

@Composable
private fun ReviewPanel(
    draft: ImportDraft,
    categories: List<CategoryDto>,
    running: Boolean,
    onChange: (ImportDraft) -> Unit,
    onImport: (createRules: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    var createRules by remember { mutableStateOf(true) }
    var checked by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(0) }
    val pages = (draft.rows.size - 1) / ROWS_PER_PAGE + 1
    val shown =
        draft.rows.indices
            .drop(page.coerceAtMost(pages - 1) * ROWS_PER_PAGE)
            .take(ROWS_PER_PAGE)
    Panel(Modifier.fillMaxWidth(), texts.stepReview) {
        Muted(texts.importCounts(draft.rows.size, draft.duplicated, draft.missing), Modifier.testTag("import-counts"))
        ReviewTable(draft, shown, categories, onChange)
        if (pages > 1) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(texts.previous, { page-- }, Modifier.testTag("previous-page"), enabled = page > 0)
                Muted("${page + 1} / $pages")
                SecondaryButton(texts.next, { page++ }, Modifier.testTag("next-page"), enabled = page < pages - 1)
            }
        }
        if (checked && draft.missing > 0) ErrorBanner(texts.categorizeFirst(draft.missing))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CheckRow(texts.createRules, createRules, { createRules = it }, "create-rules")
            Spacer(Modifier.weight(1f))
            PrimaryButton(
                texts.importRows(draft.selected),
                {
                    checked = true
                    if (draft.missing == 0) onImport(createRules)
                },
                Modifier.testTag("import"),
                enabled = !running && draft.selected > 0,
            )
        }
    }
}

@Composable
private fun ReviewTable(
    draft: ImportDraft,
    shown: List<Int>,
    categories: List<CategoryDto>,
    onChange: (ImportDraft) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    val columns =
        listOf(
            TableColumn("", 0.6f),
            TableColumn(texts.date, 1.35f),
            TableColumn(texts.description, 2.4f),
            TableColumn(texts.amount, 1.45f, alignEnd = true),
            TableColumn(texts.category, 1.9f),
            TableColumn(texts.origin, 1.8f),
        )
    DataTable(columns, shown, { "row-$it" }) { index, column ->
        val item = draft.rows[index]
        val amount = item.row.amountMinor
        when (column) {
            0 -> {
                CheckRow(
                    "",
                    item.included,
                    { onChange(draft.include(index, it)) },
                    "include-$index",
                    enabled = item.readable,
                )
            }

            1 -> {
                CellText(item.row.date?.let(formats::date) ?: "—", lines = 1)
            }

            2 -> {
                CellText(item.row.description)
            }

            3 -> {
                CellText(
                    amount?.let { formats.money(it, signed = true) } ?: "—",
                    color = if ((amount ?: 0) < 0) palette.expense else palette.accent,
                    weight = FontWeight.SemiBold,
                    lines = 1,
                )
            }

            4 -> {
                if (item.readable) {
                    SelectField(
                        "${texts.category} ${item.row.description}",
                        listOf<Pair<String?, String>>(null to texts.noCategory) +
                            categories.filter { it.kind == item.kind }.map { it.id to it.name },
                        item.categoryId,
                        { onChange(draft.categorize(index, it)) },
                        "category-$index",
                        compact = true,
                    )
                }
            }

            else -> {
                Origin(item)
            }
        }
    }
}

@Composable
private fun Origin(item: DraftRow) {
    val texts = LocalTexts.current
    val rule = item.row.ruleText
    when {
        !item.readable -> Badge(texts.unreadableRow, Tone.BAD)
        item.row.duplicated -> Badge(texts.duplicated, Tone.WARNING)
        item.chosenByUser -> Badge(texts.byYou, Tone.GOOD)
        rule != null && item.categoryId != null -> Badge(texts.byRule(rule), Tone.GOOD)
        else -> Badge(texts.toReview)
    }
}
