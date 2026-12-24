package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.request

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.SplitPartDto
import com.budgetbuddy.api.SplitRequest
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionRequest
import com.budgetbuddy.api.TransferRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.i18n.isoDate
import com.budgetbuddy.frontend.ui.CategoryField
import com.budgetbuddy.frontend.ui.ConfirmDialog
import com.budgetbuddy.frontend.ui.DateField
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Segmented
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.rememberCategoryChoice
import com.budgetbuddy.frontend.ui.rememberSubmission

/**
 * Records a transaction or a transfer, or changes or deletes [transaction].
 *
 * @param template what a new one starts with, except its date.
 */
@Composable
fun TransactionDialog(
    state: AppState,
    transaction: TransactionDto?,
    accounts: List<AccountDto>,
    categories: List<CategoryDto>,
    template: TransactionDto? = transaction,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    // An archived account only appears where it already was.
    val usable =
        accounts.filter {
            !it.archived || it.id == transaction?.accountId || it.id == transaction?.toAccountId
        }
    var kind by remember { mutableStateOf(template?.kind ?: EXPENSE) }
    var amount by remember { mutableStateOf(template?.let { formats.number(it.amountMinor) }.orEmpty()) }
    var date by remember { mutableStateOf(formats.date(transaction?.date ?: state.today)) }
    var categoryId by remember { mutableStateOf(template?.category?.id) }
    var accountId by remember {
        mutableStateOf(usable.firstOrNull { it.id == template?.accountId }?.id ?: state.usualAccount(usable)?.id)
    }
    var toAccountId by remember {
        mutableStateOf(template?.toAccountId ?: usable.firstOrNull { it.id != accountId }?.id)
    }
    var description by remember { mutableStateOf(template?.description.orEmpty()) }
    var parts by remember { mutableStateOf(emptyList<PurchasePart>()) }
    var checked by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var duplicating by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    var alike by remember { mutableStateOf<Alike?>(null) }
    val transfers = kind == TRANSFER
    val converts = transaction != null && (transaction.kind == TRANSFER) != transfers
    val ofKind = categories.filter { it.kind == kind }
    val choice = rememberCategoryChoice(state, ofKind, description, categoryId)
    val category = choice.category
    val amountMinor = formats.readAmount(amount)?.takeIf { it > 0 }
    val isoDate = formats.readDate(date)
    val others = if (transfers || converts) emptyList() else parts.map { formats.partAmount(it) }
    val rest = amountMinor?.takeIf { others.isNotEmpty() && null !in others }?.minus(others.filterNotNull().sum())
    val partsReady =
        others.isEmpty() || (rest != null && rest > 0 && parts.all { part -> ofKind.any { it.id == part.categoryId } })

    val found = alike
    if (found != null) return AlikeDialog(state, found) { onClose(true) }
    if (duplicating) return TransactionDialog(state, null, accounts, categories, transaction, onClose)
    if (deleting && transaction != null) {
        ConfirmDialog(
            texts.delete,
            texts.deleteTransactionQuestion,
            texts.yesDelete,
            submission,
            { deleting = false },
        ) {
            submission.run(transaction.deletedNotice(state, texts)) {
                if (transaction.kind ==
                    TRANSFER
                ) {
                    state.api.deleteTransfer(transaction.id)
                } else {
                    state.api.deleteTransaction(transaction.id)
                }
                onClose(true)
            }
        }
        return
    }

    suspend fun saveTransfer(request: TransferRequest) {
        when {
            transaction == null -> state.api.recordTransfer(request)
            converts -> state.api.convertToTransfer(transaction.id, request)
            else -> state.api.updateTransfer(transaction.id, request)
        }
    }

    /** Divides it as the form says; without other parts, it saves it whole. */
    suspend fun saveParts(whole: TransactionRequest) {
        val all =
            listOf(SplitPartDto(whole.categoryId, rest ?: 0)) +
                parts.mapIndexed { index, part -> SplitPartDto(part.categoryId.orEmpty(), others[index] ?: 0) }
        val request = SplitRequest(whole.accountId, whole.date, whole.description, all)
        if (transaction == null) state.api.recordSplit(request) else state.api.splitTransaction(transaction.id, request)
    }

    suspend fun save(request: TransactionRequest) {
        if (others.isNotEmpty()) return saveParts(request)
        when {
            transaction == null -> state.api.recordTransaction(request)
            converts -> state.api.convertToTransaction(transaction.id, request)
            else -> state.api.updateTransaction(transaction.id, request)
        }
    }

    /** The money of an income reached its account, so as a transfer that is the second one, and the other way round. */
    fun become(chosen: String) {
        if (transaction != null && chosen != kind && INCOME in listOf(kind, chosen) &&
            TRANSFER in listOf(kind, chosen)
        ) {
            val own = accountId
            accountId = toAccountId
            toAccountId = own
        }
        kind = chosen
    }

    fun submit() {
        checked = true
        val account = accountId ?: return
        val target = toAccountId
        if (amountMinor == null || isoDate == null || (if (transfers) target == null else category == null)) return
        if (!partsReady) return
        val done =
            when (kind) {
                TRANSFER -> texts.transferSaved
                INCOME -> texts.incomeSaved
                else -> texts.expenseSaved
            }
        submission.run(Notice(done)) {
            if (transfers) {
                saveTransfer(TransferRequest(account, target.orEmpty(), amountMinor, isoDate, description))
            } else {
                save(TransactionRequest(account, category?.id.orEmpty(), amountMinor, isoDate, description))
            }
            if (transaction == null) state.keep(LAST_ACCOUNT, account)
            val recategorized =
                transaction?.category != null && category != null && transaction.category?.id != category.id
            if (recategorized && !transfers && others.isEmpty()) {
                // Without them the change is saved all the same.
                state.attempt { alike = state.findAlike(transaction.id, description, category, accounts) }
            }
            if (alike == null) onClose(true)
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
        val nothing = accountId == null || (!transfers && ofKind.isEmpty())
        if (checked && nothing) ErrorBanner(texts.needAccountAndCategory)
        if (checked && transfers && toAccountId == null) ErrorBanner(texts.errorSameAccount)
        // A transfer is never pending, and a part of a purchase is still of that purchase.
        val stays = transaction != null && (transaction.status == "pending" || transaction.isPart)
        val kinds =
            listOf(EXPENSE to texts.expense, INCOME to texts.income, TRANSFER to texts.transfer)
                .filter { !stays || it.first != TRANSFER }
        Segmented(kinds, kind, ::become, "kind")
        if (converts) {
            Muted(
                if (transfers) texts.becomesTransfer else texts.stopsBeingTransfer,
                Modifier.testTag("converts"),
                size = 13.sp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LabeledField(
                texts.amount,
                amount,
                { amount = it },
                "amount",
                Modifier.weight(1f),
                placeholder = formats.number(0),
                keyboard = KeyboardType.Decimal,
                startsFocused = transaction == null,
                error = texts.errorAmount.takeIf { checked && amountMinor == null },
            )
            DateField(
                state,
                texts.date,
                date,
                { date = it },
                "date",
                Modifier.weight(1f),
                error = texts.errorDate(formats.date(state.today)).takeIf { checked && isoDate == null },
            )
        }
        // Before the category, which may come from it.
        LabeledField(
            texts.description,
            description,
            { description = it },
            "description",
            error = texts.errorDescription.takeIf { submission.code == ErrorCodes.INVALID_DESCRIPTION },
            onSubmit = ::submit,
        )
        val accountOptions = usable.map { it.id to it.name }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (transfers) {
                SelectField(
                    texts.fromAccount,
                    accountOptions,
                    accountId,
                    { accountId = it },
                    "account",
                    Modifier.weight(1f),
                )
                SelectField(
                    texts.toAccount,
                    accountOptions,
                    toAccountId,
                    { toAccountId = it },
                    "to-account",
                    Modifier.weight(1f),
                )
            } else {
                CategoryField(choice, checked, { categoryId = it }, Modifier.weight(1f))
                SelectField(
                    texts.account,
                    accountOptions,
                    accountId,
                    { accountId = it },
                    "account",
                    Modifier.weight(1f),
                )
            }
        }
        if (!transfers && !converts && ofKind.size > 1) {
            PurchaseParts(parts, { parts = it }, ofKind, rest, category, checked)
        }
        if (transaction != null) LinkButton(texts.duplicate, { duplicating = true }, "duplicate")
    }
}

/** What a notice calls the transaction: its description, or its category if it has none. */
val TransactionDto.shownName: String get() = description.ifEmpty { category?.name.orEmpty() }

private fun TransactionDto.deletedNotice(
    state: AppState,
    texts: Texts,
): Notice =
    if (kind == TRANSFER) {
        Notice(texts.transferDeleted) { state.api.restoreTransfer(id) }
    } else {
        Notice(texts.nameDeleted(shownName)) { state.api.restoreTransaction(id) }
    }

private const val LAST_ACCOUNT = "last-account"

/** The account of the last transaction recorded in this browser; before that, one of a bank. */
fun AppState.usualAccount(accounts: List<AccountDto>): AccountDto? =
    accounts.firstOrNull { it.id == recall(LAST_ACCOUNT) }
        ?: accounts.firstOrNull { it.type == "bank" }
        ?: accounts.firstOrNull()

/** Records a transaction from any page, which then loads again. */
@Composable
fun QuickTransaction(
    state: AppState,
    onClose: () -> Unit,
) {
    var options by remember { mutableStateOf<Pair<List<AccountDto>, List<CategoryDto>>?>(null) }
    LaunchedEffect(Unit) {
        val failure = state.attempt { options = state.api.accounts() to state.api.categories() }
        if (failure != null) {
            // The list says what fails, and lets the user try again.
            onClose()
            state.open(Page.TRANSACTIONS)
        }
    }
    options?.let { (accounts, categories) ->
        TransactionDialog(state, null, accounts, categories) { changed ->
            onClose()
            if (changed) state.reload()
        }
    }
}
