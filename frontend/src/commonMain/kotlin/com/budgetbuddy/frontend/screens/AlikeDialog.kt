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
import com.budgetbuddy.api.RuleDto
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

/** The transactions of the same merchant in another category, and the [rule] that gives another one to them. */
class Alike(
    val text: String,
    val category: CategoryDto,
    val items: List<TransactionDto>,
    val rule: RuleDto?,
    /** There is no rule for them. */
    val isNew: Boolean,
)

/** The most that the server changes at once. */
private const val MAX_ALIKE = 200
private const val MIN_TEXT = 2

/** What else could go to [category], as [transaction] has: others like it and its rule. Null if there is nothing. */
suspend fun AppState.findAlike(
    transaction: TransactionDto,
    category: CategoryDto,
    accounts: List<AccountDto>,
    categories: List<CategoryDto>,
): Alike? {
    val description = transaction.description
    val rules = api.rules()
    val rule = rules.against(category, listOf(description), categories).firstOrNull()
    val text = ImportDraft.ruleTextOf(description)
    val archived = accounts.filter { it.archived }.map { it.id }
    val items =
        if (text.length < MIN_TEXT || !description.contains(text, ignoreCase = true)) {
            emptyList()
        } else {
            api
                .transactions(TransactionFilterDto(kind = category.kind, text = text), MAX_ALIKE)
                .items
                .filter { it.id != transaction.id && it.category?.id != category.id && it.accountId !in archived }
        }
    val isNew = rules.none { description.contains(it.text, ignoreCase = true) }
    return Alike(text, category, items, rule, isNew).takeIf { items.isNotEmpty() || rule != null }
}

/** Offers to change them as well, and to remember it for what is imported. */
@Composable
fun AlikeDialog(
    state: AppState,
    alike: Alike,
    onClose: () -> Unit,
) {
    if (alike.items.isEmpty() && alike.rule != null) {
        return StaleRulesDialog(state, listOf(alike.rule), alike.category, onClose)
    }
    val texts = LocalTexts.current
    var changesRule by remember { mutableStateOf(true) }
    val submission = rememberSubmission(state)

    fun submit() {
        val before = alike.items.groupBy({ it.category?.id.orEmpty() }, { it.id })
        val done =
            Notice(texts.movedTo(alike.items.size, alike.category.name)) {
                before.forEach { (id, moved) -> state.api.reassignTransactions(ReassignRequest(moved, id)) }
            }
        submission.run(done) {
            if (changesRule) {
                when {
                    alike.rule != null -> state.api.changeRuleCategory(alike.rule.id, alike.category.id)
                    alike.isNew -> state.api.createRule(RuleRequest(alike.text, alike.category.id))
                }
            }
            state.api.reassignTransactions(ReassignRequest(alike.items.map { it.id }, alike.category.id))
            onClose()
        }
    }
    FormDialog(texts.alikeTitle, submission, onClose, ::submit, texts.applyRule(alike.category.name), asks = true) {
        Muted(texts.ruleOffer(alike.items.size, alike.text))
        if (alike.rule != null || alike.isNew) {
            val label = alike.rule?.let { texts.alsoItsRule(it.text) } ?: texts.alikeRule
            CheckRow(label, changesRule, { changesRule = it }, "alike-rule")
        }
        Muted(texts.categorySaved, size = 13.sp)
    }
}
