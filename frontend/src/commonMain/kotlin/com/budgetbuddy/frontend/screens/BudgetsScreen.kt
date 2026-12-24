package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.BudgetDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.Formats
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.Badge
import com.budgetbuddy.frontend.ui.CardGrid
import com.budgetbuddy.frontend.ui.CategoryDisc
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.NewButton
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.ProgressBar
import com.budgetbuddy.frontend.ui.RowAction
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.ScrollArea
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.Tone
import com.budgetbuddy.frontend.ui.actsAs
import com.budgetbuddy.frontend.ui.color
import com.budgetbuddy.frontend.ui.fillsPage
import com.budgetbuddy.frontend.ui.rememberSubmission

private const val CARDS_PER_ROW = 3

private class BudgetsData(
    val budgets: List<BudgetDto>,
    val categories: List<CategoryDto>,
)

@Composable
fun BudgetsScreen(state: AppState) {
    val texts = LocalTexts.current
    var version by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf<BudgetDto?>(null) }

    fun close(changed: Boolean) {
        creating = false
        edited = null
        if (changed) version++
    }
    PageHeader(texts.budgets, texts.budgetsSubtitle(LocalFormats.current.month(state.today.take(7)))) {
        NewButton(texts.newBudget, texts.newBudgetShort, "new-budget") { creating = true }
    }
    Loaded(
        state,
        version,
        load = {
            coroutineScope {
                val budgets = async { state.api.budgets(state.today.take(7)) }
                val categories = async { state.api.categories(EXPENSE) }
                BudgetsData(budgets.await(), categories.await())
            }
        },
    ) { data ->
        if (data.budgets.isEmpty()) {
            Panel { EmptyState(texts.noBudgetsYet, texts.noBudgetsNote) }
        } else {
            if (LocalNarrow.current) {
                Available(data.budgets, state.today.take(7))
                Panel(spacing = 18.dp) {
                    data.budgets.forEach { budget ->
                        val name = budget.category.name
                        BudgetRow(budget, RowAction("edit-$name", "${texts.edit} $name") { edited = budget })
                    }
                }
            } else {
                Totals(data.budgets)
                ScrollArea(Modifier.fillsPage()) {
                    CardGrid(data.budgets, CARDS_PER_ROW) { budget, card ->
                        BudgetCard(budget, { edited = budget }, card)
                    }
                }
            }
        }
        Muted(texts.budgetsNote, size = 13.sp)
        if (creating) {
            val taken = data.budgets.map { it.category.id }
            BudgetDialog(state, null, data.categories.filter { it.id !in taken }, ::close)
        }
        edited?.let { BudgetDialog(state, it, listOf(it.category), ::close) }
    }
}

@Composable
private fun Available(
    budgets: List<BudgetDto>,
    month: String,
) {
    val texts = LocalTexts.current
    val left = budgets.sumOf { it.limitMinor - it.spentMinor }
    Panel(spacing = 2.dp) {
        Muted(texts.availableIn(texts.inSentence(texts.monthNames[month.takeLast(2).toInt() - 1])))
        Heading(
            LocalFormats.current.money(left),
            Modifier.testTag("total-${texts.available}"),
            size = 32.sp,
            color = availableColor(left),
        )
    }
}

@Composable
private fun Totals(budgets: List<BudgetDto>) {
    val texts = LocalTexts.current
    val limit = budgets.sumOf { it.limitMinor }
    val spent = budgets.sumOf { it.spentMinor }
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val totals = listOf(texts.budgeted to limit, texts.spent to spent, texts.available to limit - spent)
            totals.forEach { (name, value) ->
                Column(Modifier.weight(1f)) {
                    Muted(name)
                    Heading(
                        LocalFormats.current.money(value),
                        Modifier.testTag("total-$name"),
                        size = 26.sp,
                        color = if (name == texts.available) availableColor(value) else LocalPalette.current.text,
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetCard(
    budget: BudgetDto,
    onEdit: () -> Unit,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val name = budget.category.name
    Panel(modifier.testTag("budget-$name"), spacing = 8.dp) {
        ListRow(name, "", icon = { CategoryDisc(budget.category) }) {
            SecondaryButton(
                texts.edit,
                onEdit,
                Modifier.testTag("edit-$name").semantics { contentDescription = "${texts.edit} $name" },
            )
        }
        Column {
            Heading(formats.money(budget.spentMinor), size = 26.sp)
            Muted("${texts.ofLimit(formats.money(budget.limitMinor))} · ${texts.percent(budget.percentage)}")
        }
        BudgetBar(budget)
        Row(verticalAlignment = Alignment.CenterVertically) {
            CellText(
                texts.leftOf(budget, formats),
                Modifier.weight(1f).testTag("left-$name"),
                color = budget.tone().color(),
                weight = FontWeight.SemiBold,
            )
            // In words too: not everybody tells the colours apart.
            Badge(texts.stateOf(budget), budget.tone(), Modifier.testTag("state-$name"))
        }
    }
}

/** A budget in a list: what is spent, the bar and what is left. */
@Composable
fun BudgetRow(
    budget: BudgetDto,
    action: RowAction? = null,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val tone = budget.tone()
    Row(
        Modifier.actsAs(action),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CategoryDisc(budget.category)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                CellText(budget.category.name, Modifier.weight(1f), weight = FontWeight.SemiBold, size = 16.sp)
                RowAmount(formats.money(budget.spentMinor))
            }
            BudgetBar(budget)
            Row {
                Muted(texts.ofLimit(formats.money(budget.limitMinor)), Modifier.weight(1f))
                Muted(
                    texts.leftOf(budget, formats),
                    color = tone.color(),
                )
            }
        }
    }
}

@Composable
private fun BudgetBar(budget: BudgetDto) {
    val formats = LocalFormats.current
    val figures =
        LocalTexts.current.spentOf(
            formats.money(budget.spentMinor),
            formats.money(budget.limitMinor),
            budget.percentage,
        )
    ProgressBar(budget.percentage, budget.tone(), "${budget.category.name}: $figures")
}

@Composable
private fun availableColor(left: Long) = (if (left < 0) Tone.BAD else Tone.GOOD).color()

private fun Texts.stateOf(budget: BudgetDto): String =
    when {
        budget.spentMinor > budget.limitMinor -> budgetOver
        budget.spentMinor == budget.limitMinor -> budgetSpent
        budget.tone() == Tone.WARNING -> budgetNear
        else -> budgetGood
    }

private fun Texts.leftOf(
    budget: BudgetDto,
    formats: Formats,
): String {
    val left = budget.limitMinor - budget.spentMinor
    return if (left < 0) over(formats.money(-left)) else left(formats.money(left))
}

fun BudgetDto.tone(): Tone =
    when (level) {
        "exceeded" -> Tone.BAD
        "warning" -> Tone.WARNING
        else -> Tone.GOOD
    }

/** Sets the budget of one of the [categories], or changes or removes [budget]. */
@Composable
private fun BudgetDialog(
    state: AppState,
    budget: BudgetDto?,
    categories: List<CategoryDto>,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var categoryId by remember { mutableStateOf(categories.firstOrNull()?.id) }
    var limit by remember { mutableStateOf(budget?.let { formats.number(it.limitMinor) }.orEmpty()) }
    var checked by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val limitMinor = formats.readAmount(limit)?.takeIf { it > 0 }

    fun submit() {
        checked = true
        val category = categoryId ?: return
        if (limitMinor == null) return
        submission.run(Notice(texts.saved)) {
            state.api.setBudget(category, limitMinor)
            onClose(true)
        }
    }

    fun remove() =
        submission.run {
            state.api.removeBudget(categories.first().id)
            onClose(true)
        }
    FormDialog(
        if (budget == null) texts.newBudget else texts.editBudget,
        submission,
        { onClose(false) },
        ::submit,
        onDelete = budget?.let { ::remove },
        deleteText = texts.removeBudget,
    ) {
        if (categories.isEmpty()) {
            Muted(texts.allBudgeted)
        } else {
            SelectField(
                texts.category,
                categories.map { it.id to it.name },
                categoryId,
                { categoryId = it },
                "budget-category",
                enabled = budget == null,
            )
        }
        LabeledField(
            texts.monthlyLimit,
            limit,
            { limit = it },
            "budget-limit",
            placeholder = formats.number(0),
            keyboard = KeyboardType.Decimal,
            startsFocused = true,
            error = texts.errorAmount.takeIf { checked && limitMinor == null },
            onSubmit = ::submit,
        )
    }
}
