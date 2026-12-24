package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.ktor.client.request.get

import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.ReassignRequest
import com.budgetbuddy.api.RuleDto
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.BottomPopup
import com.budgetbuddy.frontend.ui.CategoryChoice
import com.budgetbuddy.frontend.ui.CategoryField
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.PillShape
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.RoundButton
import com.budgetbuddy.frontend.ui.rememberSubmission

/** The transactions marked to change them together. All are of one kind, as a category is. */
class Selection {
    var active by mutableStateOf(false)
        private set

    var items by mutableStateOf(emptyMap<String, TransactionDto>())
        private set

    private val kind: String? get() = items.values.firstOrNull()?.kind

    fun start() {
        active = true
    }

    fun stop() {
        active = false
        items = emptyMap()
    }

    fun accepts(item: TransactionDto): Boolean =
        item.id in items || (item.category != null && (kind ?: item.kind) == item.kind && items.size < MAX_SELECTED)

    fun toggle(item: TransactionDto) {
        items = if (item.id in items) items - item.id else items + (item.id to item)
    }

    /** Marks all of [page] that fit; with nothing marked yet, those of the most common kind. */
    fun addAll(page: List<TransactionDto>) {
        val candidates = page.filter { it.category != null }
        val chosen =
            kind ?: candidates
                .groupingBy { it.kind }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
        candidates.filter { it.kind == chosen && it.id !in items && accepts(it) }.forEach { toggle(it) }
    }
}

/** The most that the server changes at once. */
private const val MAX_SELECTED = 200

/** How many there are and what to do with them, always in sight at the bottom. */
@Composable
fun SelectionBar(
    state: AppState,
    selection: Selection,
    categories: List<CategoryDto>,
    onChange: () -> Unit,
) {
    val texts = LocalTexts.current
    var choosing by remember { mutableStateOf(false) }
    val count = selection.items.size
    BottomPopup {
        Row(
            Modifier
                .background(LocalPalette.current.surface, PillShape)
                .border(1.dp, LocalPalette.current.track, PillShape)
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                .testTag("selection"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CellText(
                texts.selectedCount(count),
                Modifier.testTag("selected-count").semantics { liveRegion = LiveRegionMode.Polite },
                weight = FontWeight.SemiBold,
            )
            PrimaryButton(
                texts.changeCategory,
                { choosing = true },
                Modifier.testTag("change-category"),
                enabled = count > 0,
            )
            RoundButton(Glyph.CLOSE, texts.stopSelecting, "stop-selecting", selection::stop)
        }
    }
    if (choosing) {
        ChangeCategoryDialog(state, selection.items.values.toList(), categories) { changed ->
            choosing = false
            if (changed) {
                selection.stop()
                onChange()
            }
        }
    }
}

@Composable
private fun ChangeCategoryDialog(
    state: AppState,
    items: List<TransactionDto>,
    categories: List<CategoryDto>,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    var categoryId by remember { mutableStateOf<String?>(null) }
    var checked by remember { mutableStateOf(false) }
    var stale by remember { mutableStateOf(emptyList<RuleDto>()) }
    val submission = rememberSubmission(state)
    val choice = CategoryChoice(emptyList(), categories.filter { it.kind == items.first().kind }, "", categoryId)

    fun submit() {
        checked = true
        val category = choice.category ?: return
        // To undo it, each one goes back to where it was.
        val before = items.groupBy({ it.category?.id.orEmpty() }, { it.id })
        val done =
            Notice(texts.movedTo(items.size, category.name)) {
                before.forEach { (id, moved) -> state.api.reassignTransactions(ReassignRequest(moved, id)) }
            }
        submission.run(done) {
            state.api.reassignTransactions(ReassignRequest(items.map { it.id }, category.id))
            // Without them the change is made all the same.
            state.attempt { stale = state.api.rules().against(category, items.map { it.description }, categories) }
            if (stale.isEmpty()) onClose(true)
        }
    }
    choice.category?.takeIf { stale.isNotEmpty() }?.let { category ->
        return StaleRulesDialog(state, stale, category) { onClose(true) }
    }
    FormDialog(texts.newCategoryOf(items.size), submission, { onClose(false) }, ::submit) {
        CategoryField(choice, checked, { categoryId = it })
    }
}
