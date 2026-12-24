package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.client.request.request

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
import com.budgetbuddy.frontend.i18n.Period
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.Badge
import com.budgetbuddy.frontend.ui.CategoryChoice
import com.budgetbuddy.frontend.ui.CategoryDisc
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.CheckRow
import com.budgetbuddy.frontend.ui.DataTable
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.Pills
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.SelectLook
import com.budgetbuddy.frontend.ui.SideBySide
import com.budgetbuddy.frontend.ui.TableColumn
import com.budgetbuddy.frontend.ui.Tone
import com.budgetbuddy.frontend.ui.color
import com.budgetbuddy.frontend.ui.fillsPage
import com.budgetbuddy.frontend.ui.rememberSubmission

private const val ROWS_PER_PAGE = 50

/** Before the id of an account, to tell it from a category in the same list. */
private const val TRANSFER_WITH = "transfer-"
private val DATE_FORMATS = listOf("dd/MM/yyyy", "MM/dd/yyyy", "yyyy-MM-dd")

/** The value of the option that creates a category. */
private const val NEW_CATEGORY = "new"

private class ImportOptions(
    val accounts: List<AccountDto>,
    categories: List<CategoryDto>,
) {
    /** Grows with those that the user creates here, without losing what is being reviewed. */
    var categories by mutableStateOf(categories)
}

@Composable
fun ImportScreen(state: AppState) {
    val texts = LocalTexts.current
    var showsRules by remember { mutableStateOf(false) }
    PageHeader(if (LocalNarrow.current) texts.import else texts.importTitle, texts.importSubtitle) {
        val label = if (LocalNarrow.current) texts.rulesShort else texts.rules
        SecondaryButton(label, { showsRules = true }, Modifier.testTag("rules"))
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
    var accountId by remember { mutableStateOf((state.usualAccount(options.accounts) ?: options.accounts.first()).id) }
    var file by remember { mutableStateOf<PickedFile?>(null) }
    var preview by remember { mutableStateOf<StatementPreviewDto?>(null) }
    var draft by remember { mutableStateOf(ImportDraft(emptyList())) }
    var imported by remember { mutableStateOf<Int?>(null) }
    val submission = rememberSubmission(state)
    val phone = LocalNarrow.current

    // Only a computer has the review apart: once the columns are clear, it goes to it.
    var reviewing by remember { mutableStateOf(true) }
    val reviews = !phone && reviewing && preview != null && draft.rows.isNotEmpty()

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
        reviewing = true
        preview = null
        submission.run { read(state.rememberedColumns(account, picked)) }
    }

    fun pick() =
        submission.run {
            state.pickFile()?.let { picked ->
                file = picked
                preview = null
                reviewing = true
                read(state.rememberedColumns(accountId, picked))
            }
        }

    fun map(changed: StatementPreviewDto) {
        val picked = file ?: return
        reviewing = false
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
    var creatingFor by remember { mutableStateOf<Int?>(null) }
    creatingFor?.let { index ->
        CategoryDialog(state, null, draft.rows[index].kind, { creatingFor = null }, onCreated = { created ->
            options.categories = (options.categories + created).sortedBy { it.name.lowercase() }
            if (created.kind == draft.rows[index].kind) draft = draft.categorize(index, created.id)
        })
    }
    imported?.let { count ->
        Panel(Modifier.fillMaxWidth().testTag("import-done")) {
            Text(texts.importDone(count), color = LocalPalette.current.text, fontSize = 15.sp)
            LinkButton(
                texts.seeTransactions,
                { state.goTo(TransactionQuery(Period.All, accountId = accountId, origin = "imported").toPath()) },
                "see-imported",
            )
        }
    }
    submission.failure?.let { ErrorBanner(texts.error(it)) }
    if (!phone && preview != null && draft.rows.isNotEmpty()) {
        val steps = listOf(false to texts.tabFile, true to texts.tabReview)
        Pills(steps, reviewing, { reviewing = it }, "step")
    }
    if (!reviews) {
        Panel(Modifier.fillMaxWidth(), texts.stepFile) {
            val narrow = LocalNarrow.current
            val account: @Composable (Modifier) -> Unit = {
                SelectField(
                    texts.account,
                    options.accounts.map { it.id to it.name },
                    accountId,
                    { account -> file?.let { start(it, account) } ?: run { accountId = account } },
                    "import-account",
                    it,
                )
            }
            val chosen: @Composable (Modifier) -> Unit = {
                Row(
                    it.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Disc(Glyph.FILE, LocalPalette.current.info)
                    CellText(
                        file?.name ?: texts.fileNote,
                        Modifier.weight(1f).testTag("file-name"),
                        weight = if (file == null) FontWeight.Normal else FontWeight.SemiBold,
                        size = 15.sp,
                    )
                    SecondaryButton(
                        if (file == null) texts.chooseFile else texts.otherFile,
                        ::pick,
                        Modifier.testTag("choose-file"),
                        enabled = !submission.running,
                    )
                }
            }
            if (narrow) {
                account(Modifier)
                chosen(Modifier)
            } else {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    account(Modifier.width(280.dp))
                    chosen(Modifier.weight(1f))
                }
            }
        }
    }
    preview?.let { current ->
        if (!reviews) ColumnsPanel(current, ::map)
        if (draft.rows.isNotEmpty() && (phone || reviews)) {
            val others = options.accounts.filter { it.id != accountId }
            ReviewPanel(
                draft,
                options.categories,
                others,
                submission.running,
                { creatingFor = it },
                { draft = it },
                ::import,
            )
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
        val fields: List<@Composable (Modifier) -> Unit> =
            listOf(
                {
                    SelectField(
                        texts.date,
                        columns,
                        preview.dateColumn,
                        { value -> onChange(preview.copy(dateColumn = value)) },
                        "column-date",
                        it,
                    )
                },
                {
                    SelectField(
                        texts.description,
                        columns,
                        preview.descriptionColumn,
                        { value -> onChange(preview.copy(descriptionColumn = value)) },
                        "column-description",
                        it,
                    )
                },
                {
                    SelectField(
                        texts.amount,
                        columns,
                        preview.amountColumn,
                        { value -> onChange(preview.copy(amountColumn = value)) },
                        "column-amount",
                        it,
                    )
                },
                {
                    SelectField(
                        texts.dateFormat,
                        DATE_FORMATS.zip(listOf(texts.dayMonthYear, texts.monthDayYear, texts.yearMonthDay)),
                        preview.dateFormat,
                        { value -> onChange(preview.copy(dateFormat = value)) },
                        "column-format",
                        it,
                    )
                },
            )
        fields.chunked(if (LocalNarrow.current) 2 else fields.size).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEach { it(Modifier.weight(1f)) } }
        }
    }
}

@Composable
private fun ReviewPanel(
    draft: ImportDraft,
    categories: List<CategoryDto>,
    accounts: List<AccountDto>,
    running: Boolean,
    onCreate: (row: Int) -> Unit,
    onChange: (ImportDraft) -> Unit,
    onImport: (createRules: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val narrow = LocalNarrow.current
    var createRules by remember { mutableStateOf(true) }
    var page by remember { mutableIntStateOf(0) }
    var onlyMissing by remember { mutableStateOf(false) }
    val missing = draft.rows.indices.filter { draft.rows[it].isMissing }
    // Once each one has its category, all of them are back.
    val listed = if (onlyMissing && missing.isNotEmpty()) missing else draft.rows.indices.toList()
    val pages = (listed.size - 1) / ROWS_PER_PAGE + 1
    val current = page.coerceAtMost(pages - 1)
    val shown = listed.drop(current * ROWS_PER_PAGE).take(ROWS_PER_PAGE)

    fun show(missingOnes: Boolean) {
        onlyMissing = missingOnes
        page = 0
    }
    Panel(Modifier.fillsPage(), texts.stepReview) {
        Muted(texts.importCounts(draft.rows.size, draft.duplicated, draft.missing), Modifier.testTag("import-counts"))
        if (narrow) {
            ReviewList(draft, shown, categories, accounts, onCreate, onChange)
        } else {
            ReviewTable(draft, shown, categories, accounts, onCreate, onChange, Modifier.weight(1f))
        }
        if (pages > 1) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(texts.previous, { page = current - 1 }, Modifier.testTag("previous-page"), current > 0)
                Muted("${current + 1} / $pages")
                SecondaryButton(texts.next, { page = current + 1 }, Modifier.testTag("next-page"), current < pages - 1)
            }
        }
        SideBySide(
            1f to {
                Column(it) {
                    CheckRow(texts.createRules, createRules, { on -> createRules = on }, "create-rules")
                    if (draft.maybeRepeated > 0) {
                        Muted(
                            texts.maybeRepeatedNote(draft.maybeRepeated),
                            Modifier.testTag("maybe-repeated"),
                            color = LocalPalette.current.warning,
                        )
                        LinkButton(
                            texts.leaveOut,
                            { onChange(draft.leaveOutMaybeRepeated()) },
                            "leave-out-repeated",
                        )
                    }
                    if (draft.missing > 0) {
                        Muted(
                            texts.categorizeFirst(draft.missing),
                            Modifier.testTag("missing"),
                            color = LocalPalette.current.warning,
                        )
                        LinkButton(
                            if (onlyMissing) texts.seeAllRows else texts.seeMissing,
                            { show(!onlyMissing) },
                            "see-missing",
                        )
                    }
                }
            },
            0.5f to {
                Box(it, contentAlignment = Alignment.CenterEnd) {
                    PrimaryButton(
                        texts.importRows(draft.selected),
                        { onImport(createRules) },
                        (if (narrow) Modifier.fillMaxWidth() else Modifier).testTag("import"),
                        enabled = !running && draft.selected > 0 && draft.missing == 0,
                    )
                }
            },
        )
    }
}

/** The rows on a phone: first those that wait for a category. */
@Composable
private fun ReviewList(
    draft: ImportDraft,
    shown: List<Int>,
    categories: List<CategoryDto>,
    accounts: List<AccountDto>,
    onCreate: (row: Int) -> Unit,
    onChange: (ImportDraft) -> Unit,
) {
    val texts = LocalTexts.current
    val (missing, rest) = shown.partition { draft.rows[it].isMissing }
    if (missing.isNotEmpty()) CellText(texts.missingTitle(missing.size), weight = FontWeight.Bold, size = 17.sp)
    missing.forEach { key(it) { ReviewRow(draft, it, categories, accounts, onCreate, onChange) } }
    if (missing.isNotEmpty() && rest.isNotEmpty()) CellText(texts.theRest, weight = FontWeight.Bold, size = 17.sp)
    rest.forEach { key(it) { ReviewRow(draft, it, categories, accounts, onCreate, onChange) } }
}

@Composable
private fun ReviewRow(
    draft: ImportDraft,
    index: Int,
    categories: List<CategoryDto>,
    accounts: List<AccountDto>,
    onCreate: (row: Int) -> Unit,
    onChange: (ImportDraft) -> Unit,
) {
    val item = draft.rows[index]
    val palette = LocalPalette.current
    Row(Modifier.testTag("row-$index"), verticalAlignment = Alignment.CenterVertically) {
        IncludeCheck(draft, index, onChange)
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CellText(
                    item.row.description,
                    Modifier.weight(1f),
                    color = if (item.included) palette.text else palette.textMuted,
                    weight = FontWeight.SemiBold,
                    size = 15.sp,
                )
                DraftAmount(item)
            }
            Muted(item.row.date?.let(LocalFormats.current::date) ?: "—", size = 13.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TargetChoice(draft, index, categories, accounts, onCreate, onChange, Modifier.weight(1f, fill = false))
                if (item.settled || !item.readable || item.maybeRepeated) RowState(item)
            }
        }
    }
}

@Composable
private fun ReviewTable(
    draft: ImportDraft,
    shown: List<Int>,
    categories: List<CategoryDto>,
    accounts: List<AccountDto>,
    onCreate: (row: Int) -> Unit,
    onChange: (ImportDraft) -> Unit,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    val columns =
        listOf(
            TableColumn("", 0.5f),
            TableColumn(texts.date, 1.2f),
            TableColumn(texts.description, 2f),
            TableColumn(texts.goesTo, 2.7f),
            TableColumn(texts.status, 1.6f),
            TableColumn(texts.amount, 1.5f, alignEnd = true),
        )
    DataTable(columns, shown, { "row-$it" }, modifier, true) { index, column ->
        val item = draft.rows[index]
        val color = if (item.included) palette.text else palette.textMuted
        when (column) {
            0 -> IncludeCheck(draft, index, onChange)
            1 -> CellText(item.row.date?.let(formats::date) ?: "—", color = palette.textMuted, lines = 1)
            2 -> CellText(item.row.description, color = color, weight = FontWeight.SemiBold)
            3 -> TargetChoice(draft, index, categories, accounts, onCreate, onChange)
            4 -> RowState(item)
            else -> DraftAmount(item)
        }
    }
}

@Composable
private fun IncludeCheck(
    draft: ImportDraft,
    index: Int,
    onChange: (ImportDraft) -> Unit,
) {
    val item = draft.rows[index]
    CheckRow("", item.included, { onChange(draft.include(index, it)) }, "include-$index", enabled = item.readable)
}

@Composable
private fun TargetChoice(
    draft: ImportDraft,
    index: Int,
    categories: List<CategoryDto>,
    accounts: List<AccountDto>,
    onCreate: (row: Int) -> Unit,
    onChange: (ImportDraft) -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = LocalTexts.current
    val item = draft.rows[index]
    if (!item.readable) return
    SelectField(
        "${texts.category} ${item.row.description}",
        listOf<Pair<String?, String>>(null to texts.chooseCategory, NEW_CATEGORY to texts.createCategoryHere) +
            categories.filter { it.kind == item.kind }.map { it.id to it.name } +
            accounts.map {
                "$TRANSFER_WITH${it.id}" to
                    if (item.kind == EXPENSE) texts.transferTo(it.name) else texts.transferFrom(it.name)
            },
        item.categoryId ?: item.transferAccountId?.let { "$TRANSFER_WITH$it" },
        { chosen ->
            val account = chosen?.takeIf { it.startsWith(TRANSFER_WITH) }?.removePrefix(TRANSFER_WITH)
            when {
                chosen == NEW_CATEGORY -> onCreate(index)
                account != null -> onChange(draft.transfer(index, account))
                else -> onChange(draft.categorize(index, chosen))
            }
        },
        "category-$index",
        modifier,
        look = SelectLook.CELL,
        leading = { CategoryDisc(categories.firstOrNull { it.id == item.categoryId }, 32.dp) },
    )
}

@Composable
private fun DraftAmount(item: DraftRow) {
    val palette = LocalPalette.current
    val amount = item.row.amountMinor
    RowAmount(
        amount?.let { LocalFormats.current.money(it, signed = true) } ?: "—",
        when {
            !item.included -> palette.textMuted
            (amount ?: 0) > 0 -> palette.positive
            else -> palette.text
        },
    )
}

/** Where its category comes from, or why it is not imported. */
@Composable
private fun RowState(item: DraftRow) {
    val texts = LocalTexts.current
    val similarOn = item.row.similarOn
    when {
        !item.readable -> {
            Badge(texts.unreadableRow, Tone.BAD)
        }

        item.row.duplicated -> {
            Badge(texts.duplicated)
        }

        similarOn != null -> {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Badge(texts.maybeRepeated, Tone.WARNING)
                Muted(texts.similarOn(LocalFormats.current.date(similarOn)), size = 13.sp)
            }
        }

        item.transferAccountId != null -> {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Badge(texts.transfer, Tone.INFO)
                Muted(if (item.kind == EXPENSE) texts.notAnExpense else texts.notAnIncome, size = 13.sp)
            }
        }

        item.categoryId == null -> {
            Badge(texts.noCategory, Tone.WARNING)
        }

        item.chosenByUser -> {
            Badge(texts.byYou, Tone.GOOD)
        }

        else -> {
            Badge(texts.ruled, Tone.GOOD)
        }
    }
}
