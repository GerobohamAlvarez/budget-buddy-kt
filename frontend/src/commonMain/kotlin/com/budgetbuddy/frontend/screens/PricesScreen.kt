package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.FundDto
import com.budgetbuddy.api.FundPriceDto
import com.budgetbuddy.api.LoadPricesRequest
import com.budgetbuddy.api.PriceRowDto
import com.budgetbuddy.api.PricesFileRequest
import com.budgetbuddy.api.PricesPreviewDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.PickedFile
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.Badge
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.DataTable
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.Pills
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.TableColumn
import com.budgetbuddy.frontend.ui.Tone
import com.budgetbuddy.frontend.ui.fillsPage
import com.budgetbuddy.frontend.ui.rememberSubmission

private const val ROWS_PER_PAGE = 50

/** What changes something if it is loaded. */
private val PriceRowDto.counts get() = status == "new" || status == "changed"

/** Loads the prices of the funds from a CSV: what is new, what changes and what is already there. */
@Composable
fun PricesScreen(
    state: AppState,
    funds: List<FundDto>,
    chosen: String,
) {
    val texts = LocalTexts.current
    var fundId by remember { mutableStateOf((funds.firstOrNull { it.id == chosen } ?: funds.firstOrNull())?.id) }
    var file by remember { mutableStateOf<PickedFile?>(null) }
    var preview by remember { mutableStateOf<PricesPreviewDto?>(null) }
    val submission = rememberSubmission(state)

    fun read(
        picked: PickedFile,
        dateColumn: Int? = null,
        priceColumn: Int? = null,
    ) = submission.run {
        preview = null
        val asked = PricesFileRequest(picked.contentBase64, fundId, dateColumn, priceColumn)
        val proposed = state.api.previewPrices(asked)
        val remembered = if (dateColumn == null) state.rememberedColumns(fundId, proposed) else null
        preview =
            remembered?.let { (date, price) ->
                state.api.previewPrices(asked.copy(dateColumn = date, priceColumn = price))
            } ?: proposed
    }

    fun pick() =
        submission.run {
            state.pickFile()?.let { picked ->
                file = picked
                preview = null
            }
        }

    fun load(rows: List<PriceRowDto>) {
        val current = preview ?: return
        val prices = rows.map { FundPriceDto(it.fundId.orEmpty(), it.date.orEmpty(), it.price.orEmpty()) }
        submission.run(Notice(texts.pricesLoaded(prices.size))) {
            state.api.loadPrices(LoadPricesRequest(prices))
            state.rememberColumns(fundId, current)
            state.goTo(
                prices
                    .map { it.fundId }
                    .distinct()
                    .singleOrNull()
                    ?.let(::fundPath) ?: Page.INVESTMENTS.path,
            )
            state.reload()
        }
    }
    LaunchedEffect(file, fundId) { file?.let { read(it) } }
    // Only a computer has the review apart: once the columns are clear, it goes to it.
    var reviewing by remember(file) { mutableStateOf(true) }
    val phone = LocalNarrow.current
    val reviews = !phone && reviewing && preview?.rows?.isNotEmpty() == true
    InvestmentsSubpage(state, texts.loadPrices, texts.loadPricesSubtitle)
    if (funds.isEmpty()) {
        Panel { EmptyState(texts.noFunds, texts.noFundsNote) }
        return
    }
    submission.failure?.let { ErrorBanner(texts.error(it)) }
    if (!phone && preview?.rows?.isNotEmpty() == true) {
        val steps = listOf(false to texts.tabFile, true to texts.tabReview)
        Pills(steps, reviewing, { reviewing = it }, "step")
    }
    if (!reviews) {
        Panel(title = texts.stepFile) {
            val fund: @Composable (Modifier) -> Unit = {
                val names = funds.map { fund -> fund.id to fund.name }
                SelectField(texts.fund, names, fundId, { id -> fundId = id }, "prices-fund", it)
            }
            val name: @Composable (Modifier) -> Unit = {
                Row(
                    it.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Disc(Glyph.FILE, LocalPalette.current.info)
                    CellText(
                        file?.name ?: texts.pricesFileNote,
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
            if (LocalNarrow.current) {
                fund(Modifier)
                name(Modifier)
            } else {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    fund(Modifier.width(320.dp))
                    name(Modifier.weight(1f))
                }
            }
        }
    }
    val current = preview ?: return
    val picked = file ?: return
    if (!reviews) {
        Panel(title = texts.stepColumns) {
            val columns =
                listOf<Pair<Int?, String>>(null to texts.notChosen) +
                    current.columns.mapIndexed { index, name -> index to name.ifBlank { texts.columnName(index + 1) } }
            Muted(
                when {
                    current.dateColumn == null || current.priceColumn == null -> texts.choosePriceColumns
                    current.isinColumn != null -> texts.isinColumnNote
                    else -> texts.priceColumnNote
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SelectField(
                    texts.date,
                    columns,
                    current.dateColumn,
                    {
                        reviewing = false
                        read(picked, it, current.priceColumn)
                    },
                    "column-date",
                    Modifier.weight(1f),
                )
                SelectField(
                    texts.value,
                    columns,
                    current.priceColumn,
                    {
                        reviewing = false
                        read(picked, current.dateColumn, it)
                    },
                    "column-price",
                    Modifier.weight(1f),
                )
            }
        }
    }
    if (current.rows.isEmpty()) return
    if (phone || reviews) ReviewPrices(current.rows, funds, submission.running, ::load)
}

/** The columns that the user loaded the last time for this fund, if the file has them and they are other ones. */
private fun AppState.rememberedColumns(
    fundId: String?,
    proposed: PricesPreviewDto,
): Pair<Int, Int>? {
    val saved = recall("prices.$fundId")?.split('\n').orEmpty().map(proposed.columns::indexOf)
    if (saved.size != 2 || saved.any { it < 0 }) return null
    return (saved[0] to saved[1]).takeIf { it != proposed.dateColumn to proposed.priceColumn }
}

private fun AppState.rememberColumns(
    fundId: String?,
    preview: PricesPreviewDto,
) = keep(
    "prices.$fundId",
    listOfNotNull(preview.dateColumn, preview.priceColumn).joinToString("\n") { preview.columns[it] },
)

/** First what changes something: a file with years of prices may only bring one that is new. */
@Composable
private fun ReviewPrices(
    rows: List<PriceRowDto>,
    funds: List<FundDto>,
    running: Boolean,
    onLoad: (List<PriceRowDto>) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var page by remember(rows) { mutableIntStateOf(0) }
    val sorted = rows.sortedByDescending { it.counts }
    val loaded = rows.filter { it.counts }
    val pages = (rows.size - 1) / ROWS_PER_PAGE + 1
    val shown = sorted.drop(page * ROWS_PER_PAGE).take(ROWS_PER_PAGE)
    val names = funds.associate { it.id to it.name }
    // Which fund each row is of only matters if there are several.
    val several = rows.mapNotNull { it.fundId ?: it.isin }.distinct().size > 1

    fun PriceRowDto.fund() = names[fundId] ?: isin ?: "—"
    Panel(Modifier.fillsPage(), texts.stepPrices) {
        val count = rows.groupingBy { it.status }.eachCount()
        Muted(
            texts.priceCounts(
                rows.size,
                count["new"] ?: 0,
                count["changed"] ?: 0,
                count["repeated"] ?: 0,
                (count["unreadable"] ?: 0) + (count["unknown_fund"] ?: 0),
            ),
            Modifier.testTag("price-counts"),
        )
        if (LocalNarrow.current) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                shown.forEach { row ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            CellText(
                                row.date?.let(formats::shortDay) ?: "—",
                                weight = FontWeight.SemiBold,
                                size = 16.sp,
                            )
                            if (several) Muted(row.fund(), size = 13.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            RowAmount(row.price?.let(formats::price) ?: "—")
                            PriceState(row)
                        }
                    }
                }
            }
        } else {
            val columns =
                listOfNotNull(
                    TableColumn(texts.date, 1.2f),
                    TableColumn(texts.fund, 1.6f).takeIf { several },
                    TableColumn(texts.value, 1f, alignEnd = true),
                    TableColumn("", 0.2f),
                    TableColumn(texts.whatHappens, 2.4f),
                )
            DataTable(columns, shown, { "price-${it.date}" }, Modifier.weight(1f), true) { row, index ->
                when (columns[index].title) {
                    texts.date -> {
                        CellText(
                            row.date?.let(formats::shortDay) ?: "—",
                            weight = FontWeight.SemiBold,
                            size = 15.sp,
                        )
                    }

                    texts.fund -> {
                        CellText(row.fund(), size = 15.sp, lines = 1)
                    }

                    texts.value -> {
                        CellText(
                            row.price?.let(formats::price) ?: "—",
                            weight = FontWeight.SemiBold,
                            size = 15.sp,
                        )
                    }

                    texts.whatHappens -> {
                        PriceState(row)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (pages > 1) {
                SecondaryButton(texts.previous, { page-- }, Modifier.testTag("previous-page"), enabled = page > 0)
                Muted("${page + 1} / $pages")
                SecondaryButton(texts.next, { page++ }, Modifier.testTag("next-page"), enabled = page < pages - 1)
            }
            Spacer(Modifier.weight(1f))
            if (!LocalNarrow.current) LoadButton(loaded, running, Modifier, onLoad)
        }
        if (LocalNarrow.current) LoadButton(loaded, running, Modifier.fillMaxWidth(), onLoad)
    }
}

@Composable
private fun LoadButton(
    rows: List<PriceRowDto>,
    running: Boolean,
    modifier: Modifier,
    onLoad: (List<PriceRowDto>) -> Unit,
) {
    PrimaryButton(
        if (rows.isEmpty()) LocalTexts.current.nothingToLoad else LocalTexts.current.loadCount(rows.size),
        { onLoad(rows) },
        modifier.testTag("load"),
        enabled = !running && rows.isNotEmpty(),
    )
}

@Composable
private fun PriceState(row: PriceRowDto) {
    val texts = LocalTexts.current
    val previous = row.previous
    when (row.status) {
        "new" -> {
            Badge(texts.newPrice, Tone.GOOD)
        }

        "repeated" -> {
            Badge(texts.repeatedPrice)
        }

        "unknown_fund" -> {
            Badge(texts.unknownFund, Tone.WARNING)
        }

        "changed" -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Badge(texts.changedPrice, Tone.WARNING)
                previous?.let { Muted(texts.wasBefore(LocalFormats.current.price(it)), size = 13.sp) }
            }
        }

        else -> {
            Badge(texts.unreadableRow, Tone.BAD)
        }
    }
}
