package com.budgetbuddy.frontend.screens

import com.budgetbuddy.api.ImportRequest
import com.budgetbuddy.api.ImportRowDto
import com.budgetbuddy.api.RuleRequest
import com.budgetbuddy.api.StatementRowDto

/** A row of the statement with what the user decided about it. */
data class DraftRow(
    val row: StatementRowDto,
    val included: Boolean,
    val categoryId: String?,
    val chosenByUser: Boolean = false,
) {
    val readable: Boolean get() = row.date != null && row.amountMinor != null
    val kind: String get() = if ((row.amountMinor ?: 0) < 0) EXPENSE else INCOME
}

/** What is about to be imported. Every change gives another one. */
class ImportDraft(
    val rows: List<DraftRow>,
) {
    /** Checked, but without a category. */
    val missing: Int get() = rows.count { it.included && it.categoryId == null }
    val duplicated: Int get() = rows.count { it.row.duplicated }
    val selected: Int get() = rows.count { it.included }

    fun include(
        index: Int,
        included: Boolean,
    ) = ImportDraft(rows.mapIndexed { i, row -> if (i == index) row.copy(included = included) else row })

    /** Puts [categoryId] in the row and in those like it that have none yet. */
    fun categorize(
        index: Int,
        categoryId: String?,
    ): ImportDraft {
        val chosen = rows[index]
        val text = ruleTextOf(chosen.row.description)
        return ImportDraft(
            rows.mapIndexed { i, row ->
                val alike =
                    row.categoryId == null && row.kind == chosen.kind && text.isNotEmpty() &&
                        ruleTextOf(row.row.description).equals(text, ignoreCase = true)
                if (i == index || (categoryId != null && alike)) {
                    row.copy(categoryId = categoryId, chosenByUser = categoryId != null)
                } else {
                    row
                }
            },
        )
    }

    fun toRequest(accountId: String): ImportRequest =
        ImportRequest(
            accountId,
            rows.filter { it.included && it.readable }.mapNotNull { draft ->
                val row = draft.row
                draft.categoryId?.let { ImportRowDto(row.date.orEmpty(), row.description, row.amountMinor ?: 0, it) }
            },
        )

    /** One for each different description that the user has just categorized. */
    fun newRules(): List<RuleRequest> =
        rows
            .filter { it.included && it.chosenByUser }
            .mapNotNull { row -> row.categoryId?.let { RuleRequest(ruleTextOf(row.row.description), it) } }
            .filter { it.text.length >= MIN_RULE_LENGTH }
            .distinctBy { it.text.lowercase() }

    companion object {
        private const val MIN_RULE_LENGTH = 2
        private const val MAX_RULE_LENGTH = 80

        fun of(rows: List<StatementRowDto>): ImportDraft =
            ImportDraft(
                rows.map { DraftRow(it, it.date != null && it.amountMinor != null && !it.duplicated, it.categoryId) },
            )

        /** The description without what changes each time: dates, card and receipt numbers. */
        fun ruleTextOf(description: String): String =
            description
                .split(' ')
                .filter { word -> word.isNotEmpty() && word.none { it.isDigit() } }
                .joinToString(" ")
                .take(MAX_RULE_LENGTH)
                .trim()
    }
}
