package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.client.request.get

import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.RuleDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error

/**
 * The category of a transaction. Nothing is chosen for the user, who could save it without looking:
 * at most, what their rules say for the description.
 */
class CategoryChoice(
    private val rules: List<RuleDto>,
    private val categories: List<CategoryDto>,
    description: String,
    chosen: String?,
) {
    private val picked = categories.firstOrNull { it.id == chosen }

    /** The rule that proposes the category, if the user has not chosen one. */
    val rule: RuleDto? =
        if (picked != null) {
            null
        } else {
            // As the import does: of the rules that fit, the one that says more.
            rules
                .filter { rule -> description.contains(rule.text, ignoreCase = true) && rule.categoryId in ids }
                .maxByOrNull { it.text.length }
        }

    val category: CategoryDto? = picked ?: categories.firstOrNull { it.id == rule?.categoryId }

    private val ids get() = categories.map { it.id }

    val options: List<Pair<String?, String>> get() = categories.map { it.id to it.name }
}

/** [categories] are those of the kind of the transaction. */
@Composable
fun rememberCategoryChoice(
    state: AppState,
    categories: List<CategoryDto>,
    description: String,
    chosen: String?,
): CategoryChoice {
    var rules by remember { mutableStateOf(emptyList<RuleDto>()) }
    // Without them there is just no proposal.
    LaunchedEffect(Unit) { state.attempt { rules = state.api.rules() } }
    return CategoryChoice(rules, categories, description, chosen)
}

@Composable
fun CategoryField(
    choice: CategoryChoice,
    checked: Boolean,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = LocalTexts.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SelectField(
            texts.category,
            choice.options,
            choice.category?.id,
            onSelect,
            "category",
            error = texts.errorCategoryMissing.takeIf { checked && choice.category == null },
            placeholder = texts.notChosen,
        )
        choice.rule?.let { Muted(texts.byRule(it.text), Modifier.testTag("category-rule"), size = 13.sp) }
    }
}
