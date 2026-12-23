package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Segmented
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.rememberSubmission

/** Records a transaction, or changes or deletes [transaction]. */
@Composable
fun TransactionDialog(
    state: AppState,
    transaction: TransactionDto?,
    accounts: List<AccountDto>,
    categories: List<CategoryDto>,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var kind by remember { mutableStateOf(transaction?.category?.kind ?: EXPENSE) }
    var amount by remember { mutableStateOf(transaction?.let { formats.number(it.amountMinor) }.orEmpty()) }
    var date by remember { mutableStateOf(formats.date(transaction?.date ?: state.today)) }
    var categoryId by remember { mutableStateOf(transaction?.category?.id) }
    var accountId by remember { mutableStateOf(transaction?.accountId ?: accounts.firstOrNull()?.id) }
    var description by remember { mutableStateOf(transaction?.description.orEmpty()) }
    var checked by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val ofKind = categories.filter { it.kind == kind }
    val category = ofKind.firstOrNull { it.id == categoryId } ?: ofKind.firstOrNull()
    val amountMinor = formats.readAmount(amount)?.takeIf { it > 0 }
    val isoDate = formats.readDate(date)

    if (deleting && transaction != null) {
        FormDialog(
            texts.delete,
            submission,
            { deleting = false },
            {
                submission.run {
                    state.api.deleteTransaction(transaction.id)
                    onClose(true)
                }
            },
            texts.yesDelete,
            danger = true,
        ) { Muted(texts.deleteTransactionQuestion) }
        return
    }

    fun submit() {
        checked = true
        val account = accountId ?: return
        if (category == null || amountMinor == null || isoDate == null) return
        val request = TransactionRequest(account, category.id, amountMinor, isoDate, description)
        submission.run {
            if (transaction == null) {
                state.api.recordTransaction(request)
            } else {
                state.api.updateTransaction(transaction.id, request)
            }
            onClose(true)
        }
    }
    FormDialog(
        if (transaction == null) texts.newTransaction else texts.editTransaction,
        submission,
        { onClose(false) },
        ::submit,
        fieldCodes = setOf(ErrorCodes.INVALID_DESCRIPTION),
        onDelete = transaction?.let { { deleting = true } },
    ) {
        if (checked && (accountId == null || category == null)) ErrorBanner(texts.needAccountAndCategory)
        Segmented(listOf(EXPENSE to texts.expense, INCOME to texts.income), kind, { kind = it }, "kind")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabeledField(
                texts.amount,
                amount,
                { amount = it },
                "amount",
                Modifier.weight(1f),
                placeholder = formats.number(0),
                error = texts.errorAmount.takeIf { checked && amountMinor == null },
            )
            LabeledField(
                texts.date,
                date,
                { date = it },
                "date",
                Modifier.weight(1f),
                error = texts.errorDate(formats.date(state.today)).takeIf { checked && isoDate == null },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SelectField(
                texts.category,
                ofKind.map { it.id to it.name },
                category?.id,
                { categoryId = it },
                "category",
                Modifier.weight(1f),
            )
            SelectField(
                texts.account,
                accounts.map { it.id to it.name },
                accountId,
                { accountId = it },
                "account",
                Modifier.weight(1f),
            )
        }
        LabeledField(
            texts.description,
            description,
            { description = it },
            "description",
            error = texts.errorDescription.takeIf { submission.code == ErrorCodes.INVALID_DESCRIPTION },
            onSubmit = ::submit,
        )
    }
}
