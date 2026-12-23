package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.rememberSubmission

private const val CARDS_PER_ROW = 3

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
        PrimaryButton("+ ${texts.newAccount}", { creating = true }, Modifier.testTag("new-account"))
    }
    Loaded(state, version, load = { state.api.accounts() }) { accounts ->
        if (accounts.isEmpty()) {
            Panel { EmptyState(texts.noAccounts, texts.noAccountsNote) }
        } else {
            val (archived, active) = accounts.partition { it.archived }
            NetWorth(accounts)
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                active.chunked(CARDS_PER_ROW).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        row.forEach { AccountCard(state, it, { edited = it }, Modifier.weight(1f)) }
                        repeat(CARDS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (archived.isNotEmpty()) ArchivedPanel(state, archived) { version++ }
        }
    }
    if (creating) NewAccountDialog(state, ::close)
    edited?.let { EditAccountDialog(state, it, ::close) }
}

@Composable
private fun NetWorth(accounts: List<AccountDto>) {
    val texts = LocalTexts.current
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Muted(texts.netWorth, size = 13.sp)
                Heading(LocalFormats.current.money(accounts.sumOf { it.balanceMinor }), Modifier.testTag("net-worth"))
            }
            Muted(texts.netWorthNote)
        }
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
    Panel(title = texts.archived) {
        submission.failure?.let { ErrorBanner(texts.error(it)) }
        accounts.forEach { account ->
            Row(Modifier.testTag("archived-${account.name}"), verticalAlignment = Alignment.CenterVertically) {
                Text(account.name, Modifier.weight(1f), LocalPalette.current.text, fontSize = 15.sp)
                LinkButton(
                    texts.restore,
                    {
                        submission.run {
                            state.api.restoreAccount(account.id)
                            onChange()
                        }
                    },
                    "restore-${account.name}",
                    description = "${texts.restore} ${account.name}",
                )
            }
        }
    }
}

@Composable
private fun AccountCard(
    state: AppState,
    account: AccountDto,
    onEdit: () -> Unit,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    Panel(modifier.testTag("account-${account.name}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(account.name, Modifier.weight(1f), palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            LinkButton(texts.edit, onEdit, "edit-${account.name}", description = "${texts.edit} ${account.name}")
        }
        Muted(texts.accountType(account.type), size = 13.sp)
        Heading(
            LocalFormats.current.money(account.balanceMinor),
            Modifier.testTag("balance-${account.name}"),
            size = 26.sp,
            color = if (account.balanceMinor < 0) palette.expense else palette.text,
        )
        LinkButton(
            texts.seeTransactions,
            { state.goTo(TransactionQuery(month = null, accountId = account.id).toPath()) },
            "transactions-${account.name}",
            description = "${texts.seeTransactions}: ${account.name}",
        )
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
        submission.run {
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
    var name by remember { mutableStateOf(account.name) }
    val submission = rememberSubmission(state)

    fun submit() =
        submission.run {
            state.api.renameAccount(account.id, name)
            onClose(true)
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
        Muted(texts.archiveNote, size = 13.sp)
    }
}
