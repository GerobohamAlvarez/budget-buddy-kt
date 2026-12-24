package com.budgetbuddy.api

import kotlinx.serialization.Serializable

/**
 * A CSV of the bank. What is null is guessed from its content.
 *
 * @property contentBase64 the bytes of the file, in UTF-8 or Windows-1252.
 * @property dateFormat `dd/MM/yyyy`, `MM/dd/yyyy` or `yyyy-MM-dd`, with any separator.
 */
@Serializable
data class StatementRequest(
    val accountId: String,
    val contentBase64: String,
    val dateColumn: Int? = null,
    val descriptionColumn: Int? = null,
    val amountColumn: Int? = null,
    val dateFormat: String? = null,
) {
    override fun toString(): String = "StatementRequest(hidden)"
}

/** What would be imported. A column is null if it could not be guessed: then there are no rows. */
@Serializable
data class StatementPreviewDto(
    val columns: List<String>,
    val dateColumn: Int?,
    val descriptionColumn: Int?,
    val amountColumn: Int?,
    val dateFormat: String,
    val rows: List<StatementRowDto>,
)

/**
 * @property date null if it cannot be read, like [amountMinor]: then the row cannot be imported.
 * @property amountMinor negative if it is an expense.
 * @property duplicated the account already has it: the row was imported, or there is a movement of that day and amount.
 * @property occurrence which one it is, from 1, of the equal rows of the file; send it back to import the row.
 * @property similarOn day of a movement of the same amount, a few days away, that may be this one.
 * @property ruleText text of the rule that chose [categoryId], if any did.
 */
@Serializable
data class StatementRowDto(
    val date: String?,
    val description: String,
    val amountMinor: Long?,
    val duplicated: Boolean = false,
    val ruleText: String? = null,
    val categoryId: String? = null,
    val occurrence: Int = 1,
    val similarOn: String? = null,
)

/** Imports every row, or none if one is not valid or was imported after its preview. */
@Serializable
data class ImportRequest(
    val accountId: String,
    val rows: List<ImportRowDto>,
)

/**
 * Needs a category or another account, not both.
 *
 * @property amountMinor negative for an expense, and the category must be of that kind.
 * @property transferAccountId the row is a transfer to this account of the user, or from it if the amount is positive.
 * @property occurrence the one of the preview.
 * @property repeated import it even if it was already imported.
 */
@Serializable
data class ImportRowDto(
    val date: String,
    val description: String,
    val amountMinor: Long,
    val categoryId: String? = null,
    val transferAccountId: String? = null,
    val occurrence: Int = 1,
    val repeated: Boolean = false,
)
