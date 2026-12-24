package com.budgetbuddy.frontend.screens

import com.budgetbuddy.api.ImportRequest
import com.budgetbuddy.api.ImportRowDto
import com.budgetbuddy.api.RuleRequest
import com.budgetbuddy.api.StatementRowDto

/** A row of the statement with what the user decided about it: a category, or the other account of a transfer. */
data class DraftRow(
    val row: StatementRowDto,
    val included: Boolean,
    val categoryId: String?,
    val chosenByUser: Boolean = false,
    val transferAccountId: String? = null,
) {
    val settled: Boolean get() = categoryId != null || transferAccountId != null

    /** Checked, but without a category or an account. */
    val isMissing: Boolean get() = included && !settled
    val maybeRepeated: Boolean get() = row.similarOn != null
    val readable: Boolean get() = row.date != null && row.amountMinor != null
    val kind: String get() = if ((row.amountMinor ?: 0) < 0) EXPENSE else INCOME
}

/** What is about to be imported. Every change gives another one. */
class ImportDraft(
    val rows: List<DraftRow>,
) {
    /** Checked, but without a category or an account. */
    val missing: Int get() = rows.count { it.isMissing }

    /** Checked, though there is another like them a few days away. */
    val maybeRepeated: Int get() = rows.count { it.included && it.maybeRepeated }
    val duplicated: Int get() = rows.count { it.row.duplicated }
    val selected: Int get() = rows.count { it.included }

    fun include(
        index: Int,
        included: Boolean,
    ) = ImportDraft(rows.mapIndexed { i, row -> if (i == index) row.copy(included = included) else row })

    fun leaveOutMaybeRepeated() = ImportDraft(rows.map { if (it.maybeRepeated) it.copy(included = false) else it })

    /** Puts [categoryId] in the row and in those like it that have none yet. */
    fun categorize(
        index: Int,
        categoryId: String?,
    ): ImportDraft =
        settle(index, categoryId != null) {
            it.copy(categoryId = categoryId, transferAccountId = null, chosenByUser = categoryId != null)
        }

    /** Makes the row, and those like it that have nothing yet, a transfer with [accountId]. */
    fun transfer(
        index: Int,
        accountId: String,
    ): ImportDraft =
        settle(index, true) { it.copy(categoryId = null, transferAccountId = accountId, chosenByUser = true) }

    private fun settle(
        index: Int,
        alsoAlike: Boolean,
        change: (DraftRow) -> DraftRow,
    ): ImportDraft {
        val chosen = rows[index]
        val text = ruleTextOf(chosen.row.description)
        return ImportDraft(
            rows.mapIndexed { i, row ->
                val alike =
                    !row.settled && row.kind == chosen.kind && text.isNotEmpty() &&
                        ruleTextOf(row.row.description).equals(text, ignoreCase = true)
                if (i == index || (alsoAlike && alike)) change(row) else row
            },
        )
    }

    fun toRequest(accountId: String): ImportRequest =
        ImportRequest(
            accountId,
            rows.filter { it.included && it.readable && it.settled }.map { draft ->
                val row = draft.row
                ImportRowDto(
                    row.date.orEmpty(),
                    row.description,
                    row.amountMinor ?: 0,
                    draft.categoryId,
                    draft.transferAccountId,
                    row.occurrence,
                    // It is not checked unless the user wants it again.
                    repeated = row.duplicated,
                )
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
