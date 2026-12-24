package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.ktor.client.request.get

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.RecurrenceDto
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionFilterDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.Formats
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.dayOfWeek
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.Badge
import com.budgetbuddy.frontend.ui.CategoryDisc
import com.budgetbuddy.frontend.ui.Chevron
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.NewButton
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.PageTabs
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.RowAction
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SideBySide
import com.budgetbuddy.frontend.ui.Submission
import com.budgetbuddy.frontend.ui.Tone
import com.budgetbuddy.frontend.ui.fillsPage
import com.budgetbuddy.frontend.ui.rememberSubmission

/** The most the server gives at once. */
const val MAX_PENDING = 100

private const val SCHEDULED = "scheduled"
private const val REVIEW = "review"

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
    val tabs: @Composable () -> Unit = {
        PageTabs(state, Page.RECURRING, listOf(SCHEDULED to texts.tabScheduled, REVIEW to texts.toReview))
    }
    PageHeader(texts.recurring, texts.recurringSubtitle, tabs) {
        NewButton(texts.newRecurrence, texts.newOne, "new-recurrence") { creating = true }
    }
    if (LocalNarrow.current) tabs()
    if (state.tabs[Page.RECURRING] == REVIEW) {
        ReviewPanel(state)
        // To schedule one, it needs what the other tab loads.
        if (creating) state.tabs[Page.RECURRING] = SCHEDULED
        return
    }
    Loaded(state, version, load = { state.loadRecurring() }) { data ->
        val scheduled: @Composable (Modifier) -> Unit = {
            Panel(it, texts.scheduled.takeIf { data.recurrences.isNotEmpty() }, spacing = 4.dp, scrolls = true) {
                if (data.recurrences.isEmpty()) EmptyState(texts.noRecurrences, texts.noRecurrencesNote)
                data.recurrences.forEach { item ->
                    RecurrenceRow(item, data.categories, state.today) { edited = item }
                }
            }
        }
        val waiting: @Composable (Modifier) -> Unit = {
            PendingPanel(state, data.pending, { item -> changed = item }, it) { version++ }
        }
        val paid: @Composable (Modifier) -> Unit = {
            val formats = LocalFormats.current
            Panel(it, texts.paidThisMonth, spacing = 4.dp, scrolls = true) {
                data.paid.forEach { item ->
                    TransactionRow(item, "${formats.day(item.date, state.today)} · ${item.place()}")
                }
            }
        }
        val rest = listOfNotNull(waiting.takeIf { data.pending.isNotEmpty() }, paid.takeIf { data.paid.isNotEmpty() })
        when {
            LocalNarrow.current -> {
                if (data.pending.isNotEmpty()) waiting(Modifier)
                scheduled(Modifier)
                if (data.paid.isNotEmpty()) paid(Modifier)
            }

            rest.isEmpty() -> {
                scheduled(Modifier.fillsPage())
            }

            else -> {
                SideBySide(
                    1f to scheduled,
                    1f to {
                        Column(it, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            rest.forEach { panel -> panel(Modifier.weight(1f)) }
                        }
                    },
                    fills = true,
                )
            }
        }
        if (creating) RecurrenceDialog(state, null, data.accounts, data.categories, ::close)
        edited?.let { RecurrenceDialog(state, it, data.accounts, data.categories, ::close) }
        changed?.let { TransactionDialog(state, it, data.accounts, data.categories, onClose = ::close) }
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
            pending.await().items.sortedBy { it.date },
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
    modifier: Modifier,
    onChange: () -> Unit,
) {
    val texts = LocalTexts.current
    val submission = rememberSubmission(state)
    var confirmingAll by remember { mutableStateOf(false) }
    val all: @Composable () -> Unit = {
        if (pending.size > 1) LinkButton(texts.confirmAll, { confirmingAll = true }, "confirm-all")
    }
    if (confirmingAll) {
        ConfirmAll(state, pending) {
            confirmingAll = false
            onChange()
        }
    }
    Panel(modifier, texts.toConfirm, all, spacing = 6.dp, scrolls = true) {
        Muted(texts.toConfirmNote)
        submission.failure?.let { ErrorBanner(texts.error(it)) }
        pending.forEach { item ->
            val action = RowAction("change-${item.description}", "${texts.edit} ${item.description}") { onEdit(item) }
            PendingCard(state, item, submission, onChange, action)
        }
    }
}

/** Asks before confirming every [pending] transaction. [onClose] loads them again, as some may be confirmed. */
@Composable
private fun ConfirmAll(
    state: AppState,
    pending: List<TransactionDto>,
    onClose: () -> Unit,
) {
    val texts = LocalTexts.current
    val submission = rememberSubmission(state)
    // If one fails, trying again goes on from there.
    var left by remember { mutableStateOf(pending) }
    val total = LocalFormats.current.money(left.sumOf { it.signedMinor }, signed = true)
    FormDialog(
        texts.confirmAll,
        submission,
        onClose,
        {
            val done =
                Notice(texts.allConfirmed(pending.size)) { pending.forEach { state.api.reopenTransaction(it.id) } }
            submission.run(done) {
                while (left.isNotEmpty()) {
                    state.api.payTransaction(left.first().id)
                    left = left.drop(1)
                }
                onClose()
            }
        },
        texts.confirm,
        asks = true,
    ) { Muted(texts.confirmAllQuestion(left.size, total)) }
}

/** A pending transaction in a narrow space: the buttons go below. */
@Composable
fun PendingCard(
    state: AppState,
    item: TransactionDto,
    submission: Submission,
    onChange: () -> Unit,
    action: RowAction? = null,
) {
    val formats = LocalFormats.current
    Column(Modifier.testTag("pending-${item.description}"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ListRow(
            item.description,
            LocalTexts.current.due(item, state.today, formats),
            action = action,
            icon = { CategoryDisc(item.category) },
        ) { RowAmount(formats.money(item.signedMinor, signed = true)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettleButtons(state, item, submission, Modifier.weight(1f), onChange)
        }
    }
}

@Composable
private fun SettleButtons(
    state: AppState,
    item: TransactionDto,
    submission: Submission,
    modifier: Modifier,
    onChange: () -> Unit,
) {
    val texts = LocalTexts.current

    fun settle(
        done: Notice,
        call: suspend () -> Unit,
    ) = submission.run(done) {
        call()
        onChange()
    }
    SecondaryButton(
        texts.skip,
        {
            settle(Notice(texts.nameSkipped(item.shownName)) { state.api.restoreTransaction(item.id) }) {
                state.api.skipTransaction(item.id)
            }
        },
        modifier
            .testTag("skip-${item.description}")
            .semantics { contentDescription = "${texts.skip} ${item.description}" },
        enabled = !submission.running,
    )
    PrimaryButton(
        texts.confirm,
        {
            settle(Notice(texts.nameConfirmed(item.shownName)) { state.api.reopenTransaction(item.id) }) {
                state.api.payTransaction(item.id)
            }
        },
        modifier
            .testTag("pay-${item.description}")
            .semantics { contentDescription = "${texts.confirm} ${item.description}" },
        enabled = !submission.running,
    )
}

private val TransactionDto.signedMinor: Long get() = if (kind == INCOME) amountMinor else -amountMinor

private fun Texts.due(
    item: TransactionDto,
    today: String,
    formats: Formats,
): String = if (item.date == today) dueToday else dueOn(formats.day(item.date, today))

@Composable
private fun RecurrenceRow(
    item: RecurrenceDto,
    categories: List<CategoryDto>,
    today: String,
    onEdit: () -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val category = categories.firstOrNull { it.id == item.categoryId }
    val income = item.kind == INCOME
    val next = item.nextDate?.let { texts.nextOn(formats.day(it, today)) } ?: texts.ended
    ListRow(
        item.description,
        if (LocalNarrow.current) {
            texts.frequencyOf(item)
        } else {
            listOfNotNull(category?.name, texts.frequencyOf(item), next).joinToString(" · ")
        },
        action = RowAction("edit-${item.description}", "${texts.edit} ${item.description}", onEdit),
        icon = { CategoryDisc(category) },
    ) {
        RowAmount(
            formats.money(if (income) item.amountMinor else -item.amountMinor, signed = true),
            if (income) LocalPalette.current.positive else LocalPalette.current.text,
        )
        Chevron()
    }
}

/** `Cada mes, el día 5`. */
private fun Texts.frequencyOf(recurrence: RecurrenceDto): String {
    val (_, month, day) = recurrence.startsOn.split('-').map { it.toInt() }
    return when (recurrence.frequency) {
        "weekly" -> weeklyOn(dayNames[dayOfWeek(recurrence.startsOn)])
        "yearly" -> yearlyOn(day, monthNames[month - 1])
        else -> monthlyOn(day)
    }
}
