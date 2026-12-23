package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.RecurrenceDto
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionFilterDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.dayOfWeek
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.DataTable
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.TableColumn
import com.budgetbuddy.frontend.ui.rememberSubmission

private const val MAX_PENDING = 100

private class RecurringData(
    val recurrences: List<RecurrenceDto>,
    val pending: List<TransactionDto>,
    val paid: List<TransactionDto>,
    val accounts: List<AccountDto>,
    val categories: List<CategoryDto>,
)

@Composable
fun RecurringScreen(state: AppState) {
    val texts = LocalTexts.current
    var version by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf<RecurrenceDto?>(null) }
    var changed by remember { mutableStateOf<TransactionDto?>(null) }

    fun close(saved: Boolean) {
        creating = false
        edited = null
        changed = null
        if (saved) version++
    }
    PageHeader(texts.recurring, texts.recurringSubtitle) {
        PrimaryButton("+ ${texts.newRecurrence}", { creating = true }, Modifier.testTag("new-recurrence"))
    }
    Loaded(state, version, load = { state.loadRecurring() }) { data ->
        if (data.pending.isNotEmpty()) PendingPanel(state, data.pending, { changed = it }) { version++ }
        Panel(title = texts.scheduled.takeIf { data.recurrences.isNotEmpty() }) {
            if (data.recurrences.isEmpty()) {
                EmptyState(texts.noRecurrences, texts.noRecurrencesNote)
            } else {
                RecurrenceTable(data) { edited = it }
            }
        }
        if (data.paid.isNotEmpty()) Panel(title = texts.paidThisMonth) { TransactionTable(data.paid) }
        if (creating) RecurrenceDialog(state, null, data.accounts, data.categories, ::close)
        edited?.let { RecurrenceDialog(state, it, data.accounts, data.categories, ::close) }
        changed?.let { TransactionDialog(state, it, data.accounts, data.categories, ::close) }
    }
}

private suspend fun AppState.loadRecurring(): RecurringData =
    coroutineScope {
        val recurrences = async { api.recurrences() }
        val pending = async { api.transactions(TransactionFilterDto(status = "pending"), MAX_PENDING) }
        val filter = TransactionFilterDto(today.take(7), status = "paid", origin = "recurring")
        val paid = async { api.transactions(filter, MAX_PENDING) }
        val accounts = async { api.accounts() }
        val categories = async { api.categories() }
        RecurringData(
            recurrences.await(),
            pending.await().items,
            paid.await().items,
            accounts.await(),
            categories.await(),
        )
    }

@Composable
private fun PendingPanel(
    state: AppState,
    pending: List<TransactionDto>,
    onEdit: (TransactionDto) -> Unit,
    onChange: () -> Unit,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    val submission = rememberSubmission(state)

    fun settle(call: suspend () -> Unit) =
        submission.run {
            call()
            onChange()
        }
    Panel(title = texts.toConfirm) {
        Muted(texts.toConfirmNote)
        submission.failure?.let { ErrorBanner(texts.error(it)) }
        pending.forEach { item ->
            HorizontalDivider(color = palette.border)
            Row(
                Modifier.testTag("pending-${item.description}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    CellText(item.description, weight = FontWeight.SemiBold)
                    Muted("${LocalFormats.current.date(item.date)} · ${item.accountName}", size = 13.sp)
                }
                Amount(item)
                LinkButton(
                    texts.skip,
                    { settle { state.api.skipTransaction(item.id) } },
                    "skip-${item.description}",
                    description = "${texts.skip} ${item.description}",
                )
                LinkButton(
                    texts.edit,
                    { onEdit(item) },
                    "change-${item.description}",
                    description = "${texts.edit} ${item.description}",
                )
                PrimaryButton(
                    texts.confirm,
                    { settle { state.api.payTransaction(item.id) } },
                    Modifier.testTag("pay-${item.description}"),
                    enabled = !submission.running,
                )
            }
        }
    }
}

@Composable
private fun RecurrenceTable(
    data: RecurringData,
    onEdit: (RecurrenceDto) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    val columns =
        listOf(
            TableColumn(texts.description, 1.9f),
            TableColumn(texts.frequency, 2f),
            TableColumn(texts.account, 1.4f),
            TableColumn(texts.category, 1.4f),
            TableColumn(texts.amount, 1.4f, alignEnd = true),
            TableColumn(texts.nextDate, 1.5f, alignEnd = true),
            TableColumn("", 1.1f, alignEnd = true),
        )
    DataTable(columns, data.recurrences, { "recurrence-${it.description}" }) { item, column ->
        when (column) {
            0 -> {
                CellText(item.description, weight = FontWeight.SemiBold)
            }

            1 -> {
                CellText(texts.frequencyOf(item))
            }

            2 -> {
                CellText(
                    data.accounts
                        .firstOrNull { it.id == item.accountId }
                        ?.name
                        .orEmpty(),
                )
            }

            3 -> {
                CellText(
                    data.categories
                        .firstOrNull { it.id == item.categoryId }
                        ?.name
                        .orEmpty(),
                )
            }

            4 -> {
                val income = item.kind == INCOME
                CellText(
                    formats.money(if (income) item.amountMinor else -item.amountMinor, signed = true),
                    color = if (income) palette.accent else palette.expense,
                    weight = FontWeight.SemiBold,
                    lines = 1,
                )
            }

            5 -> {
                CellText(item.nextDate?.let(formats::date) ?: texts.ended, lines = 1)
            }

            else -> {
                LinkButton(
                    texts.edit,
                    { onEdit(item) },
                    "edit-${item.description}",
                    description = "${texts.edit} ${item.description}",
                )
            }
        }
    }
}

/** `Mensual · día 5`. */
private fun Texts.frequencyOf(recurrence: RecurrenceDto): String {
    val (_, month, day) = recurrence.startsOn.split('-').map { it.toInt() }
    return when (recurrence.frequency) {
        "weekly" -> weeklyOn(dayNames[dayOfWeek(recurrence.startsOn)])
        "yearly" -> yearlyOn(day, inSentence(monthNames[month - 1]))
        else -> monthlyOn(day)
    }
}
