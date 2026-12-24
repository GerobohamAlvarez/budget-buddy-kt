package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.FundDto
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Period
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.categoryColor
import com.budgetbuddy.frontend.ui.CardGrid
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.Chevron
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.NewButton
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.RowAction
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.ScrollArea
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.color
import com.budgetbuddy.frontend.ui.fillsPage
import com.budgetbuddy.frontend.ui.glyph
import com.budgetbuddy.frontend.ui.rememberSubmission

private const val CARDS_PER_ROW = 3

private class AccountsData(
    val accounts: List<AccountDto>,
    private val funds: List<FundDto>,
) {
    /** A fund without prices yet is worth what it cost, as in the dashboard. */
    val fundsMinor: Long = funds.sumOf { it.worthMinor }
    val fundsCostMinor: Long = funds.sumOf { it.costMinor }

    fun fundsOf(account: AccountDto): Long = funds.filter { it.accountId == account.id }.sumOf { it.worthMinor }

    private val FundDto.worthMinor: Long get() = valueMinor ?: costMinor
}

private suspend fun AppState.loadAccounts(): AccountsData =
    coroutineScope {
        val accounts = async { api.accounts() }
        val funds = async { api.portfolio().funds }
        AccountsData(accounts.await(), funds.await())
    }

@Composable
fun AccountsScreen(state: AppState) {
    val texts = LocalTexts.current
    var version by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf<AccountDto?>(null) }

    fun close(changed: Boolean) {
        creating = false
        edited = null
        if (changed) version++
    }
    PageHeader(texts.accounts, texts.accountsSubtitle) {
        NewButton(texts.newAccount, texts.newOne, "new-account") { creating = true }
    }
    Loaded(state, version, load = { state.loadAccounts() }) { data ->
        val accounts = data.accounts
        if (accounts.isEmpty()) {
            Panel { EmptyState(texts.noAccounts, texts.noAccountsNote) }
        } else {
            val (archived, active) = accounts.partition { it.archived }
            NetWorth(data)
            if (LocalNarrow.current) {
                Panel(spacing = 4.dp) {
                    active.forEach { account -> AccountRow(account, data.fundsOf(account)) { edited = account } }
                }
            } else {
                ScrollArea(Modifier.fillsPage(), 16.dp) {
                    CardGrid(
                        active,
                        CARDS_PER_ROW,
                    ) { account, card ->
                        AccountCard(
                            state,
                            account,
                            data.fundsOf(account),
                            { edited = account },
                            card,
                        )
                    }
                    if (archived.isNotEmpty()) ArchivedPanel(state, archived) { version++ }
                }
            }
            if (LocalNarrow.current && archived.isNotEmpty()) ArchivedPanel(state, archived) { version++ }
        }
    }
    if (creating) NewAccountDialog(state, ::close)
    edited?.let { EditAccountDialog(state, it, ::close) }
}

@Composable
private fun NetWorth(data: AccountsData) {
    val netWorthMinor = data.accounts.sumOf { it.balanceMinor } + data.fundsMinor
    Panel(spacing = 2.dp) {
        Muted(LocalTexts.current.netWorth)
        Heading(LocalFormats.current.money(netWorthMinor), Modifier.testTag("net-worth"))
        if (data.fundsMinor > 0) Breakdown(netWorthMinor, data.fundsMinor, data.fundsCostMinor)
    }
}

@Composable
private fun ArchivedPanel(
    state: AppState,
    accounts: List<AccountDto>,
    onChange: () -> Unit,
) {
    val texts = LocalTexts.current
    val submission = rememberSubmission(state)

    fun restore(account: AccountDto) =
        submission.run {
            state.api.restoreAccount(account.id)
            onChange()
        }
    Panel(title = texts.archived) {
        submission.failure?.let { ErrorBanner(texts.error(it)) }
        accounts.forEach { account ->
            ListRow(
                account.name,
                texts.accountType(account.type),
                Modifier.testTag("archived-${account.name}"),
                icon = { Disc(Glyph.ARCHIVE) },
            ) {
                SecondaryButton(
                    texts.restore,
                    { restore(account) },
                    Modifier
                        .testTag("restore-${account.name}")
                        .semantics { contentDescription = "${texts.restore} ${account.name}" },
                    enabled = !submission.running,
                )
            }
        }
    }
}

@Composable
private fun AccountDisc(account: AccountDto) {
    val (glyph, color) =
        when (account.type) {
            "card" -> Glyph.CARD to "#1F5AA6"
            "cash" -> Glyph.CASH to "#15803D"
            "savings" -> Glyph.SAVINGS to "#0F766E"
            "investment" -> Glyph.TREND to "#7C3AED"
            else -> Glyph.BANK to "#2E9BC9"
        }
    Disc(glyph, categoryColor(color, LocalPalette.current))
}

@Composable
private fun TransactionsLink(
    state: AppState,
    account: AccountDto,
) {
    val text = LocalTexts.current.seeTransactions
    LinkButton(
        text,
        { state.goTo(TransactionQuery(Period.All, accountId = account.id).toPath()) },
        "transactions-${account.name}",
        Modifier.offset(x = (-8).dp),
        description = "$text: ${account.name}",
    )
}

@Composable
private fun AccountRow(
    account: AccountDto,
    fundsMinor: Long,
    onEdit: () -> Unit,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    val formats = LocalFormats.current
    val totalMinor = account.balanceMinor + fundsMinor
    ListRow(
        account.name,
        if (fundsMinor > 0) {
            "${texts.inBalance} ${formats.money(account.balanceMinor)}\n${texts.funds} ${formats.money(fundsMinor)}"
        } else {
            texts.accountType(account.type)
        },
        action = RowAction("edit-${account.name}", "${texts.edit} ${account.name}", onEdit),
        icon = { AccountDisc(account) },
    ) {
        RowAmount(
            formats.money(totalMinor),
            if (totalMinor < 0) palette.danger else palette.text,
        )
        Chevron()
    }
}

@Composable
private fun AccountCard(
    state: AppState,
    account: AccountDto,
    fundsMinor: Long,
    onEdit: () -> Unit,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    Panel(modifier.testTag("account-${account.name}")) {
        ListRow(account.name, texts.accountType(account.type), icon = { AccountDisc(account) }) {
            SecondaryButton(
                texts.edit,
                onEdit,
                Modifier
                    .testTag("edit-${account.name}")
                    .semantics { contentDescription = "${texts.edit} ${account.name}" },
            )
        }
        val formats = LocalFormats.current
        val totalMinor = account.balanceMinor + fundsMinor
        Heading(
            formats.money(totalMinor),
            Modifier.testTag("balance-${account.name}"),
            size = 26.sp,
            color = if (totalMinor < 0) palette.danger else palette.text,
        )
        if (fundsMinor > 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(texts.inBalance to account.balanceMinor, texts.inFunds to fundsMinor).forEach { (name, minor) ->
                    Column(Modifier.weight(1f)) {
                        Muted(name, size = 13.sp)
                        CellText(formats.money(minor), weight = FontWeight.SemiBold)
                    }
                }
            }
        }
        TransactionsLink(state, account)
    }
}

private val ACCOUNT_TYPES = listOf("bank", "card", "cash", "savings", "investment")

private fun Texts.accountType(type: String): String =
    when (type) {
        "bank" -> typeBank
        "card" -> typeCard
        "cash" -> typeCash
        "savings" -> typeSavings
        "investment" -> typeInvestment
        else -> type
    }

@Composable
private fun NewAccountDialog(
    state: AppState,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("bank") }
    var balance by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val balanceMinor = if (balance.isBlank()) 0 else formats.readAmount(balance)

    fun submit() {
        checked = true
        if (name.isBlank() || balanceMinor == null) return
        submission.run(Notice(texts.saved)) {
            state.api.openAccount(NewAccountRequest(name, type, balanceMinor))
            onClose(true)
        }
    }
    FormDialog(
        texts.newAccount,
        submission,
        { onClose(false) },
        ::submit,
        fieldCodes = setOf(ErrorCodes.INVALID_NAME),
    ) {
        LabeledField(
            texts.name,
            name,
            { name = it },
            "account-name",
            startsFocused = true,
            error =
                texts.required.takeIf { checked && name.isBlank() }
                    ?: texts.errorInvalidName.takeIf { submission.code == ErrorCodes.INVALID_NAME },
        )
        SelectField(texts.type, ACCOUNT_TYPES.map { it to texts.accountType(it) }, type, { type = it }, "account-type")
        LabeledField(
            texts.openingBalance,
            balance,
            { balance = it },
            "account-balance",
            placeholder = formats.number(0),
            error = texts.errorBalance.takeIf { checked && balanceMinor == null },
            onSubmit = ::submit,
        )
        Muted(texts.openingBalanceNote, size = 13.sp)
    }
}

@Composable
private fun EditAccountDialog(
    state: AppState,
    account: AccountDto,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var name by remember { mutableStateOf(account.name) }
    val before = account.openingBalanceMinor
    var opening by remember { mutableStateOf((if (before < 0) "−" else "") + formats.number(before)) }
    var checked by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val openingMinor = if (opening.isBlank()) 0 else formats.readAmount(opening)

    fun submit() {
        checked = true
        if (openingMinor == null) return
        submission.run(Notice(texts.saved)) {
            if (name != account.name) state.api.renameAccount(account.id, name)
            if (openingMinor != before) state.api.changeOpeningBalance(account.id, openingMinor)
            onClose(true)
        }
    }

    fun archive() =
        submission.run {
            state.api.archiveAccount(account.id)
            onClose(true)
        }
    FormDialog(
        texts.editAccount,
        submission,
        { onClose(false) },
        ::submit,
        onDelete = ::archive,
        deleteText = texts.archive,
    ) {
        LabeledField(texts.name, name, { name = it }, "account-name", onSubmit = ::submit)
        LabeledField(
            texts.openingBalance,
            opening,
            { opening = it },
            "account-balance",
            error = texts.errorBalance.takeIf { checked && openingMinor == null },
            onSubmit = ::submit,
        )
        Muted(
            if (openingMinor == null || openingMinor == before) {
                texts.openingBalanceNote
            } else {
                texts.balanceWithOpening(formats.money(account.balanceMinor - before + openingMinor))
            },
            Modifier.testTag("opening-note"),
            size = 13.sp,
        )
        Muted(texts.archiveNote, size = 13.sp)
        if (LocalNarrow.current) TransactionsLink(state, account)
    }
}
