package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.client.request.request

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.RecurrenceDto
import com.budgetbuddy.api.RecurrenceRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.ui.ConfirmDialog
import com.budgetbuddy.frontend.ui.DateField
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Segmented
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.rememberSubmission

/** Schedules a transaction that repeats, or changes or stops [recurrence]. */
@Composable
fun RecurrenceDialog(
    state: AppState,
    recurrence: RecurrenceDto?,
    accounts: List<AccountDto>,
    categories: List<CategoryDto>,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val usable = accounts.filter { !it.archived }
    var kind by remember { mutableStateOf(recurrence?.kind ?: EXPENSE) }
    var description by remember { mutableStateOf(recurrence?.description.orEmpty()) }
    var amount by remember { mutableStateOf(recurrence?.let { formats.number(it.amountMinor) }.orEmpty()) }
    var frequency by remember { mutableStateOf(recurrence?.frequency ?: "monthly") }
    var categoryId by remember { mutableStateOf(recurrence?.categoryId) }
    var accountId by remember { mutableStateOf(recurrence?.accountId ?: state.usualAccount(usable)?.id) }
    var startsOn by remember { mutableStateOf(formats.date(recurrence?.startsOn ?: state.today)) }
    var endsOn by remember { mutableStateOf(recurrence?.endsOn?.let(formats::date).orEmpty()) }
    var checked by remember { mutableStateOf(false) }
    var stopping by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val ofKind = categories.filter { it.kind == kind }
    val category = ofKind.firstOrNull { it.id == categoryId } ?: ofKind.firstOrNull()
    val amountMinor = formats.readAmount(amount)?.takeIf { it > 0 }
    val start = formats.readDate(startsOn)
    val end = formats.readDate(endsOn)
    val dateError = texts.errorDate(formats.date(state.today))

    if (stopping && recurrence != null) {
        ConfirmDialog(texts.stop, texts.stopQuestion, texts.yesStop, submission, { stopping = false }) {
            submission.run {
                state.api.stopRecurrence(recurrence.id)
                onClose(true)
            }
        }
        return
    }

    fun submit() {
        checked = true
        val account = accountId ?: return
        val validEnd = endsOn.isBlank() || end != null
        if (category == null || amountMinor == null || start == null || !validEnd || description.isBlank()) return
        val request = RecurrenceRequest(account, category.id, amountMinor, description, frequency, start, end)
        submission.run(Notice(texts.saved)) {
            if (recurrence == null) {
                state.api.createRecurrence(request)
            } else {
                state.api.updateRecurrence(recurrence.id, request)
            }
            onClose(true)
        }
    }
    FormDialog(
        if (recurrence == null) texts.newRecurrence else texts.editRecurrence,
        submission,
        { onClose(false) },
        ::submit,
        fieldCodes = setOf(ErrorCodes.INVALID_PERIOD, ErrorCodes.INVALID_DESCRIPTION),
        onDelete = recurrence?.let { { stopping = true } },
        deleteText = texts.stop,
    ) {
        if (checked && (accountId == null || category == null)) ErrorBanner(texts.needAccountAndCategory)
        Segmented(listOf(EXPENSE to texts.expense, INCOME to texts.income), kind, { kind = it }, "kind")
        LabeledField(
            texts.description,
            description,
            { description = it },
            "description",
            startsFocused = recurrence == null,
            error =
                texts.required.takeIf { checked && description.isBlank() }
                    ?: texts.errorDescription.takeIf { submission.code == ErrorCodes.INVALID_DESCRIPTION },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabeledField(
                texts.amount,
                amount,
                { amount = it },
                "amount",
                Modifier.weight(1f),
                placeholder = formats.number(0),
                keyboard = KeyboardType.Decimal,
                error = texts.errorAmount.takeIf { checked && amountMinor == null },
            )
            SelectField(
                texts.frequency,
                listOf("weekly" to texts.weekly, "monthly" to texts.monthly, "yearly" to texts.yearly),
                frequency,
                { frequency = it },
                "frequency",
                Modifier.weight(1f),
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
                usable.map { it.id to it.name },
                accountId,
                { accountId = it },
                "account",
                Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(
                state,
                texts.startsOn,
                startsOn,
                { startsOn = it },
                "starts-on",
                Modifier.weight(1f),
                error = dateError.takeIf { checked && start == null },
            )
            DateField(
                state,
                texts.endsOn,
                endsOn,
                { endsOn = it },
                "ends-on",
                Modifier.weight(1f),
                error =
                    dateError.takeIf { checked && endsOn.isNotBlank() && end == null }
                        ?: texts.errorPeriod.takeIf { submission.code == ErrorCodes.INVALID_PERIOD },
                onSubmit = ::submit,
            )
        }
        if (recurrence != null) Muted(texts.recurrenceNote, size = 13.sp)
    }
}
