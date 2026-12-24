package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.RuleDto
import com.budgetbuddy.api.RuleRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.CategoryDisc
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.color
import com.budgetbuddy.frontend.ui.rememberSubmission

/** What a new or changed rule would change among the transactions that were already there. */
private class RuleOffer(
    val rule: RuleDto,
    val count: Int,
)

/** The rules that categorize what is imported: adds, changes and deletes them. */
@Composable
fun RulesDialog(
    state: AppState,
    categories: List<CategoryDto>,
    onClose: () -> Unit,
) {
    val texts = LocalTexts.current
    var version by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf<String?>(null) }
    var offer by remember { mutableStateOf<RuleOffer?>(null) }
    var applied by remember { mutableStateOf<String?>(null) }
    var checked by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf<RuleDto?>(null) }
    val submission = rememberSubmission(state)
    val textCodes = setOf(ErrorCodes.INVALID_RULE_TEXT, ErrorCodes.RULE_TEXT_TAKEN)

    fun edit(rule: RuleDto?) {
        edited = rule
        applied = null
        text = rule?.text.orEmpty()
        categoryId = rule?.categoryId
        checked = false
    }

    /** Its text is what it is, so another text is another rule. */
    suspend fun save(category: String): RuleDto {
        val old = edited
        if (old != null && old.text.equals(text.trim(), ignoreCase = true)) {
            if (category != old.categoryId) state.api.changeRuleCategory(old.id, category)
            return old.copy(categoryId = category)
        }
        val rule = RuleDto(state.api.createRule(RuleRequest(text.trim(), category)), text.trim(), category)
        old?.let { state.api.deleteRule(it.id) }
        return rule
    }

    fun submit() {
        checked = true
        val category = categoryId ?: return
        offer = null
        applied = null
        submission.run {
            val rule = save(category)
            edit(null)
            version++
            offer = RuleOffer(rule, state.api.ruleMatches(rule.id)).takeIf { it.count > 0 }
        }
    }

    fun apply(accepted: RuleOffer) =
        submission.run {
            state.api.applyRule(accepted.rule.id)
            val name = categories.firstOrNull { it.id == accepted.rule.categoryId }?.name.orEmpty()
            applied = texts.movedTo(accepted.count, name)
            offer = null
        }

    fun remove(rule: RuleDto) =
        submission.run {
            state.api.deleteRule(rule.id)
            version++
        }
    // One thing at a time: with many rules, what is under them or over them is out of sight.
    val asked = offer
    if (asked != null) {
        val name = categories.firstOrNull { it.id == asked.rule.categoryId }?.name.orEmpty()
        FormDialog(texts.rules, submission, onClose, { apply(asked) }, texts.applyRule(name)) {
            Muted(texts.ruleOffer(asked.count, asked.rule.text), Modifier.testTag("rule-offer"))
            LinkButton(texts.leaveThem, { offer = null }, "leave-them")
        }
        return
    }
    FormDialog(
        texts.rules,
        submission,
        onClose,
        ::submit,
        if (edited == null) texts.addRule else texts.save,
        textCodes,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabeledField(
                texts.ruleText,
                text,
                { text = it },
                "rule-text",
                Modifier.weight(1f),
                error = submission.code?.takeIf { it in textCodes }?.let { texts.error(it) },
                onSubmit = ::submit,
            )
            SelectField(
                texts.category,
                categories.map<CategoryDto, Pair<String?, String>> { it.id to it.name },
                categoryId,
                { categoryId = it },
                "rule-category",
                Modifier.weight(1f),
                error = texts.errorCategoryMissing.takeIf { checked && categoryId == null },
                placeholder = texts.notChosen,
            )
        }
        if (edited == null) {
            Muted(texts.rulesNote, size = 13.sp)
            applied?.let { Muted(it, Modifier.testTag("rule-applied")) }
            HorizontalDivider(color = LocalPalette.current.track)
            Loaded(state, version, load = { state.api.rules() }) { rules ->
                if (rules.isEmpty()) Muted(texts.noRules)
                rules.forEach { rule ->
                    val category = categories.firstOrNull { it.id == rule.categoryId }
                    ListRow(
                        rule.text,
                        category?.name.orEmpty(),
                        Modifier.testTag("rule-${rule.text}"),
                        icon = { CategoryDisc(category) },
                    ) {
                        LinkButton(
                            texts.edit,
                            { edit(rule) },
                            "edit-${rule.text}",
                            Modifier.padding(end = 16.dp),
                            description = "${texts.edit} ${rule.text}",
                        )
                        LinkButton(
                            texts.delete,
                            { remove(rule) },
                            "delete-${rule.text}",
                            description = "${texts.delete} ${rule.text}",
                            danger = true,
                        )
                    }
                }
            }
        } else {
            LinkButton(texts.stopEditing, { edit(null) }, "cancel-rule")
        }
    }
}
