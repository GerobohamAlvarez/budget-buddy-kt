package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.NewCategoryRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.ColorPicker
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.Segmented
import com.budgetbuddy.frontend.ui.Swatch
import com.budgetbuddy.frontend.ui.rememberSubmission

const val EXPENSE = "expense"
const val INCOME = "income"

private val COLORS =
    listOf(
        "#1F5AA6",
        "#B54708",
        "#2E9BC9",
        "#7C3AED",
        "#BE185D",
        "#15803D",
        "#E0A030",
        "#0F766E",
        "#B91C1C",
        "#6B7280",
    )

@Composable
fun CategoriesScreen(state: AppState) {
    val texts = LocalTexts.current
    var version by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf<CategoryDto?>(null) }
    var kind by remember { mutableStateOf("") }

    fun close(changed: Boolean) {
        creating = false
        edited = null
        if (changed) version++
    }
    PageHeader(texts.categories, texts.categoriesSubtitle) {
        PrimaryButton("+ ${texts.newCategory}", { creating = true }, Modifier.testTag("new-category"))
    }
    Segmented(
        listOf("" to texts.all, EXPENSE to texts.expenses, INCOME to texts.incomes),
        kind,
        { kind = it },
        "filter-kind",
    )
    Loaded(state, version, load = { state.api.categories() }) { categories ->
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf(EXPENSE to texts.expenses, INCOME to texts.incomes)
                .filter { kind.isEmpty() || kind == it.first }
                .forEach { (value, title) ->
                    CategoryPanel(title, categories.filter { it.kind == value }, { edited = it }, Modifier.weight(1f))
                }
        }
    }
    if (creating) CategoryDialog(state, null, kind.ifEmpty { EXPENSE }, ::close)
    edited?.let { CategoryDialog(state, it, it.kind, ::close) }
}

@Composable
private fun CategoryPanel(
    title: String,
    categories: List<CategoryDto>,
    onEdit: (CategoryDto) -> Unit,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    Panel(modifier, title) {
        if (categories.isEmpty()) Muted(texts.noCategories)
        categories.forEach { category ->
            HorizontalDivider(color = palette.border)
            Row(
                Modifier.padding(vertical = 2.dp).testTag("category-${category.name}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Swatch(category.color)
                Text(category.name, Modifier.weight(1f), palette.text, fontSize = 15.sp)
                LinkButton(
                    texts.edit,
                    { onEdit(category) },
                    "edit-${category.name}",
                    description = "${texts.edit} ${category.name}",
                )
            }
        }
    }
}

/** Creates a category, or changes [category]. */
@Composable
private fun CategoryDialog(
    state: AppState,
    category: CategoryDto?,
    initialKind: String,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    var kind by remember { mutableStateOf(initialKind) }
    var name by remember { mutableStateOf(category?.name.orEmpty()) }
    var color by remember { mutableStateOf(category?.color ?: COLORS.first()) }
    var checked by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val nameCodes = setOf(ErrorCodes.INVALID_NAME, ErrorCodes.CATEGORY_NAME_TAKEN)

    fun submit() {
        checked = true
        if (name.isBlank()) return
        submission.run {
            if (category == null) {
                state.api.createCategory(NewCategoryRequest(name, kind, color))
            } else {
                if (name != category.name) state.api.renameCategory(category.id, name)
                if (color != category.color) state.api.changeCategoryColor(category.id, color)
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
    ) {
        if (category == null) {
            Segmented(listOf(EXPENSE to texts.expense, INCOME to texts.income), kind, { kind = it }, "category-kind")
        }
        LabeledField(
            texts.name,
            name,
            { name = it },
            "category-name",
            error =
                texts.required.takeIf { checked && name.isBlank() }
                    ?: submission.code?.takeIf { it in nameCodes }?.let { texts.error(it) },
            onSubmit = ::submit,
        )
        ColorPicker(texts.color, (COLORS + color).distinct(), color) { color = it }
    }
}
