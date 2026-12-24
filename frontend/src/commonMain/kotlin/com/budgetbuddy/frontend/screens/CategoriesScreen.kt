package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.client.request.delete

import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.NewCategoryRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.CATEGORY_COLORS
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.categoryColor
import com.budgetbuddy.frontend.ui.CategoryDisc
import com.budgetbuddy.frontend.ui.Chevron
import com.budgetbuddy.frontend.ui.ColorPicker
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.IconPicker
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.NewButton
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.RowAction
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.Segmented
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.SideBySide
import com.budgetbuddy.frontend.ui.TwoColumns
import com.budgetbuddy.frontend.ui.color
import com.budgetbuddy.frontend.ui.rememberSubmission

const val EXPENSE = "expense"
const val INCOME = "income"
const val TRANSFER = "transfer"

@Composable
fun CategoriesScreen(state: AppState) {
    val texts = LocalTexts.current
    var version by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    var kind by remember { mutableStateOf(EXPENSE) }
    var edited by remember { mutableStateOf<CategoryDto?>(null) }
    var deleted by remember { mutableStateOf<Pair<CategoryDto, List<CategoryDto>>?>(null) }

    fun close(changed: Boolean) {
        creating = false
        edited = null
        deleted = null
        if (changed) version++
    }
    var showsRules by remember { mutableStateOf(false) }
    PageHeader(texts.categories, texts.categoriesSubtitle) {
        SecondaryButton(texts.rulesShort, { showsRules = true }, Modifier.testTag("rules"))
        NewButton(texts.newCategory, texts.newOne, "new-category") { creating = true }
    }
    Loaded(state, version, load = { state.api.categories() }) { categories ->
        if (showsRules) {
            RulesDialog(state, categories) {
                showsRules = false
                version++
            }
        }
        val (incomes, expenses) = categories.partition { it.kind == INCOME }
        if (LocalNarrow.current) {
            Segmented(listOf(EXPENSE to texts.expenses, INCOME to texts.incomes), kind, { kind = it }, "filter-kind")
            CategoryPanel(null, if (kind == INCOME) incomes else expenses, { edited = it }, Modifier)
        } else {
            SideBySide(
                1f to { CategoryPanel(texts.expenses, expenses, { category -> edited = category }, it) },
                1f to { CategoryPanel(texts.incomes, incomes, { category -> edited = category }, it) },
                fills = true,
            )
        }
        edited?.let {
            CategoryDialog(state, it, it.kind, ::close) {
                deleted = it to categories
                edited = null
            }
        }
    }
    if (creating) CategoryDialog(state, null, kind, ::close)
    deleted?.let { DeleteCategoryDialog(state, it.first, it.second, ::close) }
}

@Composable
private fun CategoryPanel(
    title: String?,
    categories: List<CategoryDto>,
    onEdit: (CategoryDto) -> Unit,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    Panel(modifier, title, spacing = 4.dp, scrolls = true) {
        if (categories.isEmpty()) Muted(texts.noCategories)
        categories.forEach { category ->
            ListRow(
                category.name,
                texts.transactionCount(category.transactionCount).replaceFirstChar { it.uppercase() },
                action = RowAction("edit-${category.name}", "${texts.edit} ${category.name}") { onEdit(category) },
                icon = { CategoryDisc(category) },
            ) { Chevron() }
        }
    }
}

/** Creates a category, or changes [category]. */
@Composable
internal fun CategoryDialog(
    state: AppState,
    category: CategoryDto?,
    initialKind: String,
    onClose: (changed: Boolean) -> Unit,
    onCreated: (CategoryDto) -> Unit = {},
    onDelete: (() -> Unit)? = null,
) {
    val texts = LocalTexts.current
    var kind by remember { mutableStateOf(initialKind) }
    var name by remember { mutableStateOf(category?.name.orEmpty()) }
    var color by remember { mutableStateOf(category?.color ?: CATEGORY_COLORS.first()) }
    var icon by remember { mutableStateOf(category?.icon ?: "other") }
    var checked by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val nameCodes = setOf(ErrorCodes.INVALID_NAME, ErrorCodes.CATEGORY_NAME_TAKEN)

    val shownColor = categoryColor(color, LocalPalette.current)

    fun submit() {
        checked = true
        if (name.isBlank()) return
        submission.run(Notice(texts.saved)) {
            if (category == null) {
                val id = state.api.createCategory(NewCategoryRequest(name, kind, color, icon))
                onCreated(CategoryDto(id, name.trim(), kind, color, icon = icon))
            } else {
                if (name != category.name) state.api.renameCategory(category.id, name)
                if (color != category.color) state.api.changeCategoryColor(category.id, color)
                if (icon != category.icon) state.api.changeCategoryIcon(category.id, icon)
            }
            onClose(true)
        }
    }
    FormDialog(
        if (category == null) texts.newCategory else texts.editCategory,
        submission,
        { onClose(false) },
        ::submit,
        fieldCodes = nameCodes,
        onDelete = onDelete,
        wide = true,
    ) {
        val look: @Composable ColumnScope.() -> Unit = {
            if (category == null) {
                val kinds = listOf(EXPENSE to texts.expense, INCOME to texts.income)
                Segmented(kinds, kind, { kind = it }, "category-kind")
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Disc(Glyph.ofCategories[icon] ?: Glyph.DOTS, shownColor, 56.dp)
                LabeledField(
                    texts.name,
                    name,
                    { name = it },
                    "category-name",
                    startsFocused = category == null,
                    error =
                        texts.required.takeIf { checked && name.isBlank() }
                            ?: submission.code?.takeIf { it in nameCodes }?.let { texts.error(it) },
                    onSubmit = ::submit,
                )
            }
            ColorPicker(texts.color, (CATEGORY_COLORS + color).distinct(), color) { color = it }
        }
        TwoColumns(look) { IconPicker(texts.icon, texts.iconNames, icon, shownColor) { icon = it } }
    }
}

/** Deletes [category]. What it has goes to another of its kind, among [categories]. */
@Composable
private fun DeleteCategoryDialog(
    state: AppState,
    category: CategoryDto,
    categories: List<CategoryDto>,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val others = categories.filter { it.kind == category.kind && it.id != category.id }
    var replacement by remember {
        mutableStateOf(if (category.transactionCount > 0) others.firstOrNull()?.id else null)
    }
    val submission = rememberSubmission(state)
    FormDialog(
        texts.deleteCategoryQuestion(category.name),
        submission,
        { onClose(false) },
        {
            submission.run {
                state.api.deleteCategory(category.id, replacement)
                onClose(true)
            }
        },
        if (replacement == null) texts.delete else texts.moveAndDelete,
        danger = true,
    ) {
        if (category.transactionCount > 0) Muted(texts.deleteCategoryMoves(category.transactionCount))
        SelectField(
            texts.moveTo,
            listOf<Pair<String?, String>>(null to texts.notChosen) + others.map { it.id to it.name },
            replacement,
            { replacement = it },
            "replacement",
        )
        Muted(texts.deleteCategoryNote, size = 13.sp)
    }
}
