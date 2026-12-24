package com.budgetbuddy.frontend.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.RuleDto
import com.budgetbuddy.api.RuleRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.rememberSubmission

/**
 * The rules that would still give another category to what has just gone to [category]. As in the server, the one with
 * the longest text wins, among those of the same kind.
 */
fun List<RuleDto>.against(
    category: CategoryDto,
    descriptions: List<String>,
    categories: List<CategoryDto>,
): List<RuleDto> {
    val ofKind = categories.filter { it.kind == category.kind }.map { it.id }.toSet()
    val byLength = filter { it.categoryId in ofKind }.sortedByDescending { it.text.length }
    return descriptions
        .mapNotNull { description -> byLength.firstOrNull { description.contains(it.text, ignoreCase = true) } }
        .filter { it.categoryId != category.id }
        .distinctBy { it.id }
}

/** A rule for [text] among [rules]; if there is one of the same kind, it changes its category. */
suspend fun AppState.remember(
    text: String,
    category: CategoryDto,
    rules: List<RuleDto>,
    categories: List<CategoryDto>,
) {
    val rule = rules.firstOrNull { it.text.equals(text, ignoreCase = true) }
    when {
        rule == null -> {
            api.createRule(RuleRequest(text, category.id))
        }

        rule.categoryId != category.id && categories.any { it.id == rule.categoryId && it.kind == category.kind } -> {
            api.changeRuleCategory(rule.id, category.id)
        }
    }
}

/** Asks if [rules] have to give [category] from now on: what changed can be an exception. */
@Composable
fun StaleRulesDialog(
    state: AppState,
    rules: List<RuleDto>,
    category: CategoryDto,
    onClose: () -> Unit,
) {
    val texts = LocalTexts.current
    val submission = rememberSubmission(state)

    fun submit() =
        submission.run(Notice(texts.saved)) {
            rules.forEach { state.api.changeRuleCategory(it.id, category.id) }
            onClose()
        }
    FormDialog(texts.staleRulesTitle(rules.size), submission, onClose, ::submit, texts.changeRules, asks = true) {
        Muted(texts.staleRules(rules.map { it.text }, category.name), Modifier.testTag("stale-rules"))
        Muted(texts.categorySaved, size = 13.sp)
    }
}
