package com.budgetbuddy.frontend.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.ReassignRequest
import com.budgetbuddy.api.RuleRequest
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionFilterDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.ui.CheckRow
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.rememberSubmission

/** The other transactions with [text] that are not in [category], where one like them has just gone. */
class Alike(
    val text: String,
    val category: CategoryDto,
    val items: List<TransactionDto>,
)

/** The most that the server changes at once. */
private const val MAX_ALIKE = 200
private const val MIN_TEXT = 2

/** Those of the same merchant as [description], or null if there are none to change. */
suspend fun AppState.findAlike(
    id: String,
    description: String,
    category: CategoryDto,
    accounts: List<AccountDto>,
): Alike? {
    val text = ImportDraft.ruleTextOf(description)
    if (text.length < MIN_TEXT || !description.contains(text, ignoreCase = true)) return null
    val archived = accounts.filter { it.archived }.map { it.id }
    val items =
        api
            .transactions(TransactionFilterDto(kind = category.kind, text = text), MAX_ALIKE)
            .items
            .filter { it.id != id && it.category?.id != category.id && it.accountId !in archived }
    return Alike(text, category, items).takeIf { items.isNotEmpty() }
}

/** Offers to change them as well, and to remember it for what is imported. */
@Composable
fun AlikeDialog(
    state: AppState,
    alike: Alike,
    onClose: () -> Unit,
) {
    val texts = LocalTexts.current
    var createsRule by remember { mutableStateOf(true) }
    val submission = rememberSubmission(state)

    fun submit() {
        val before = alike.items.groupBy({ it.category?.id.orEmpty() }, { it.id })
        val done =
            Notice(texts.movedTo(alike.items.size, alike.category.name)) {
                before.forEach { (id, moved) -> state.api.reassignTransactions(ReassignRequest(moved, id)) }
            }
        submission.run(done) {
            if (createsRule) state.remember(alike.text, alike.category.id)
            state.api.reassignTransactions(ReassignRequest(alike.items.map { it.id }, alike.category.id))
            onClose()
        }
    }
    FormDialog(texts.alikeTitle, submission, onClose, ::submit, texts.applyRule(alike.category.name), asks = true) {
        Muted(texts.ruleOffer(alike.items.size, alike.text))
        CheckRow(texts.alikeRule, createsRule, { createsRule = it }, "alike-rule")
        Muted(texts.alikeSaved, size = 13.sp)
    }
}

/** A rule for [text]; if there is one, it changes its category. */
private suspend fun AppState.remember(
    text: String,
    categoryId: String,
) {
    val rule = api.rules().firstOrNull { it.text.equals(text, ignoreCase = true) }
    when {
        rule == null -> api.createRule(RuleRequest(text, categoryId))
        rule.categoryId != categoryId -> api.changeRuleCategory(rule.id, categoryId)
    }
}
