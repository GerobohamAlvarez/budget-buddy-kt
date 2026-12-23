package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import io.ktor.client.request.delete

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

/** The rules that categorize what is imported: adds and deletes them. */
@Composable
fun RulesDialog(
    state: AppState,
    categories: List<CategoryDto>,
    onClose: () -> Unit,
) {
    val texts = LocalTexts.current
    var version by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf(categories.firstOrNull()?.id) }
    val submission = rememberSubmission(state)
    val textCodes = setOf(ErrorCodes.INVALID_RULE_TEXT, ErrorCodes.RULE_TEXT_TAKEN)

    fun add() {
        val category = categoryId ?: return
        submission.run {
            state.api.createRule(RuleRequest(text.trim(), category))
            text = ""
            version++
        }
    }

    fun remove(rule: RuleDto) =
        submission.run {
            state.api.deleteRule(rule.id)
            version++
        }
    FormDialog(texts.rules, submission, onClose, ::add, texts.addRule, fieldCodes = textCodes) {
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
                        texts.delete,
                        { remove(rule) },
                        "delete-${rule.text}",
                        description = "${texts.delete} ${rule.text}",
                        danger = true,
                    )
                }
            }
        }
        HorizontalDivider(color = LocalPalette.current.track)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabeledField(
                texts.ruleText,
                text,
                { text = it },
                "rule-text",
                Modifier.weight(1f),
                error = submission.code?.takeIf { it in textCodes }?.let { texts.error(it) },
                onSubmit = ::add,
            )
            SelectField(
                texts.category,
                categories.map { it.id to it.name },
                categoryId,
                { categoryId = it },
                "rule-category",
                Modifier.weight(1f),
            )
        }
        Muted(texts.rulesNote, size = 13.sp)
    }
}
