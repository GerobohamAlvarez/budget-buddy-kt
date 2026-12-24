package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.FundDto
import com.budgetbuddy.api.FundRequest
import com.budgetbuddy.api.OrderDto
import com.budgetbuddy.api.OrderRequest
import com.budgetbuddy.api.PriceDto
import com.budgetbuddy.api.TransferRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.ConfirmDialog
import com.budgetbuddy.frontend.ui.DateField
import com.budgetbuddy.frontend.ui.FieldShape
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Segmented
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.TwoColumns
import com.budgetbuddy.frontend.ui.rememberSubmission

const val BUY = "buy"
const val SELL = "sell"

/** Creates a fund, or changes [fund]. */
@Composable
fun FundDialog(
    state: AppState,
    fund: FundDto?,
    data: InvestmentsData,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val accounts = data.accounts.filter { it in data.payingAccounts || it.id == fund?.accountId }
    var name by remember { mutableStateOf(fund?.name.orEmpty()) }
    var isin by remember { mutableStateOf(fund?.isin.orEmpty()) }
    var accountId by remember { mutableStateOf(fund?.accountId ?: accounts.firstOrNull()?.id.orEmpty()) }
    var checked by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)

    fun submit() {
        checked = true
        if (name.isBlank() || isin.isBlank()) return
        val request = FundRequest(name, isin, accountId)
        submission.run(Notice(texts.saved)) {
            if (fund == null) state.api.createFund(request) else state.api.changeFund(fund.id, request)
            onClose(true)
        }
    }
    FormDialog(
        if (fund == null) texts.newFund else texts.editFund,
        submission,
        { onClose(false) },
        ::submit,
        fieldCodes = setOf(ErrorCodes.INVALID_NAME, ErrorCodes.INVALID_ISIN, ErrorCodes.ISIN_TAKEN),
    ) {
        LabeledField(
            texts.name,
            name,
            { name = it },
            "fund-name",
            startsFocused = fund == null,
            error =
                texts.required.takeIf { checked && name.isBlank() }
                    ?: texts.errorInvalidName.takeIf { submission.code == ErrorCodes.INVALID_NAME },
        )
        LabeledField(
            "ISIN",
            isin,
            { isin = it },
            "fund-isin",
            placeholder = "IE000ZYRH0Q7",
            note = texts.isinNote,
            error =
                texts.required.takeIf { checked && isin.isBlank() }
                    ?: submission.code
                        ?.takeIf { it == ErrorCodes.INVALID_ISIN || it == ErrorCodes.ISIN_TAKEN }
                        ?.let(texts::error),
            onSubmit = ::submit,
        )
        SelectField(
            texts.payingAccount,
            accounts.map { it.id to it.name },
            accountId,
            { accountId = it },
            "fund-account",
        )
        Muted(if (fund == null) texts.payingAccountNote else texts.changedAccountNote, size = 13.sp)
    }
}

/** Records an order that is already settled, or corrects or deletes [order]. */
@Composable
fun OrderDialog(
    state: AppState,
    order: OrderDto?,
    fund: FundDto,
    data: InvestmentsData,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var side by remember { mutableStateOf(order?.side ?: BUY) }
    var fundId by remember { mutableStateOf(fund.id) }
    var date by remember { mutableStateOf(formats.date(order?.date ?: state.today)) }
    var executed by remember { mutableStateOf(order?.executedOn?.let(formats::date).orEmpty()) }
    var amount by remember { mutableStateOf(order?.let { formats.number(it.amountMinor) }.orEmpty()) }
    var units by remember { mutableStateOf(order?.let { formats.decimal(it.units) }.orEmpty()) }
    var checked by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    // For the money that the account lacks: where it comes from, and the order that is already saved without it.
    var source by remember { mutableStateOf<String?>(null) }
    var recorded by remember { mutableStateOf<SavedOrder?>(null) }

    // The order that the server says is just like another one: sent again, the user means it.
    var repeated by remember { mutableStateOf<OrderRequest?>(null) }
    val submission = rememberSubmission(state)
    val isoDate = formats.readDate(date)
    val executedOn = formats.readDate(executed)
    val wrongExecuted = executed.isNotBlank() && executedOn == null
    val amountMinor = formats.readAmount(amount)?.takeIf { it > 0 }
    val typedUnits = formats.readDecimal(units)
    val request =
        if (isoDate != null && amountMinor != null && typedUnits != null && !wrongExecuted) {
            OrderRequest(side, isoDate, amountMinor, typedUnits, executedOn = executedOn)
        } else {
            null
        }
    val account = data.accountOf(data.funds.first { it.id == fundId })
    val waiting = waitingAfter(request, order, account)
    val missing = waiting?.takeIf { it < 0 && order == null && side == BUY }?.let { -it }
    val sources = data.accounts.filter { !it.archived && it.type != INVESTMENT }

    fun submit() {
        checked = true
        val sent = request ?: return
        val insists = sent == repeated
        submission.run(Notice(texts.saved)) {
            repeated = sent
            if (order == null) {
                val saved = recorded
                if (saved != null && saved.fundId == fundId) {
                    if (saved.request != sent) state.api.correctOrder(fundId, saved.id, sent)
                    recorded = saved.copy(request = sent)
                } else {
                    val id = state.api.recordOrder(fundId, sent.copy(evenIfRepeated = insists))
                    recorded = SavedOrder(fundId, id, sent)
                    saved?.let { state.api.deleteOrder(it.fundId, it.id) }
                }
                val from = source
                if (missing != null && from != null && account != null) {
                    state.api.recordTransfer(TransferRequest(from, account.id, missing, sent.date))
                }
            } else {
                state.api.correctOrder(fundId, order.id, sent)
            }
            onClose(true)
        }
    }
    if (order != null && deleting) {
        ConfirmDialog(
            texts.deleteOrder,
            texts.deleteOrderNote,
            texts.delete,
            submission,
            { deleting = false },
        ) {
            submission.run(Notice(texts.orderDeleted)) {
                state.api.deleteOrder(fund.id, order.id)
                onClose(true)
            }
        }
        return
    }
    val insists = submission.code == ErrorCodes.ORDER_REPEATED && request == repeated
    FormDialog(
        if (order == null) texts.newOrder else texts.editOrder,
        submission,
        { onClose(recorded != null) },
        ::submit,
        submitText = if (insists) texts.saveAnyway else texts.save,
        fieldCodes =
            setOf(
                ErrorCodes.FUTURE_DATE,
                ErrorCodes.EXECUTED_AFTER_SETTLED,
                ErrorCodes.INVALID_UNITS,
                ErrorCodes.NOT_ENOUGH_UNITS,
            ),
        onDelete = order?.let { { deleting = true } },
        wide = true,
    ) {
        val fields: @Composable ColumnScope.() -> Unit = {
            Segmented(listOf(BUY to texts.purchase, SELL to texts.sale), side, { side = it }, "order-side")
            SelectField(
                texts.fund,
                data.funds.map { it.id to it.name },
                fundId,
                { fundId = it },
                "order-fund",
                enabled = order == null,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DateField(
                    state,
                    if (side == BUY) texts.chargedOn else texts.paidOn,
                    date,
                    { date = it },
                    "order-date",
                    Modifier.weight(1f),
                    error =
                        texts.errorDate(formats.date(state.today)).takeIf { checked && isoDate == null }
                            ?: texts.errorFutureDate.takeIf { submission.code == ErrorCodes.FUTURE_DATE },
                )
                LabeledField(
                    if (side == BUY) texts.chargedAmount else texts.paidAmount,
                    amount,
                    { amount = it },
                    "order-amount",
                    Modifier.weight(1f),
                    placeholder = formats.number(0),
                    keyboard = KeyboardType.Decimal,
                    error = texts.errorAmount.takeIf { checked && amountMinor == null },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LabeledField(
                    texts.units,
                    units,
                    { units = it },
                    "order-units",
                    Modifier.weight(1f),
                    keyboard = KeyboardType.Decimal,
                    error =
                        texts.errorUnits.takeIf { checked && typedUnits == null }
                            ?: submission.code
                                ?.takeIf { it == ErrorCodes.INVALID_UNITS || it == ErrorCodes.NOT_ENOUGH_UNITS }
                                ?.let(texts::error),
                    onSubmit = ::submit,
                )
                DateField(
                    state,
                    texts.executedOn,
                    executed,
                    { executed = it },
                    "order-executed",
                    Modifier.weight(1f),
                    error =
                        texts.errorDate(formats.date(state.today)).takeIf { checked && wrongExecuted }
                            ?: texts.errorExecutedAfterSettled.takeIf {
                                submission.code == ErrorCodes.EXECUTED_AFTER_SETTLED
                            },
                )
            }
        }
        TwoColumns(fields) {
            Muted(texts.executedNote, size = 13.sp)
            OrderSummary(request, waiting)
            if (missing != null && sources.isNotEmpty()) {
                SelectField(
                    texts.bringMoney(formats.money(missing)),
                    listOf<Pair<String?, String>>(null to texts.dontBringMoney) + sources.map { it.id to it.name },
                    source,
                    { source = it },
                    "order-source",
                )
            }
            Muted(texts.settledNote, size = 13.sp)
        }
    }
}

/** An order that is saved while the transfer for its money is not. */
private data class SavedOrder(
    val fundId: String,
    val id: String,
    val request: OrderRequest,
)

/** What is left in [account] with the order, instead of [before] if it corrects one. */
private fun waitingAfter(
    request: OrderRequest?,
    before: OrderDto?,
    account: AccountDto?,
): Long? {
    fun effect(
        side: String,
        minor: Long,
    ) = if (side == BUY) -minor else minor
    return request?.let {
        (account?.balanceMinor ?: 0) + effect(it.side, it.amountMinor) -
            (before?.let { old -> effect(old.side, old.amountMinor) } ?: 0)
    }
}

/** What each unit costs and what is left [waiting] in the account, worked out while the user types. */
@Composable
private fun OrderSummary(
    request: OrderRequest?,
    waiting: Long?,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val palette = LocalPalette.current
    val each = request?.let { formats.price(formats.each(it.amountMinor, it.units)) }
    Column(
        Modifier.fillMaxWidth().background(palette.control, FieldShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val figures = listOf(texts.priceOfUnit to each, texts.waitingAfter to waiting?.let { formats.money(it) })
        figures.forEach { (name, value) ->
            Row {
                Muted(name, Modifier.weight(1f), size = 15.sp)
                CellText(value ?: "—", Modifier.testTag("order-$name"), weight = FontWeight.SemiBold, size = 15.sp)
            }
        }
        if (waiting != null && waiting < 0) {
            Muted(texts.missingMoney, Modifier.testTag("missing-money"), size = 13.sp, color = palette.warning)
        }
    }
}

/** Writes the price of a day, or corrects or deletes [price]. */
@Composable
fun PriceDialog(
    state: AppState,
    fund: FundDto,
    price: PriceDto?,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var date by remember { mutableStateOf(formats.date(price?.date ?: state.today)) }
    var value by remember { mutableStateOf(price?.let { formats.decimal(it.price) }.orEmpty()) }
    var checked by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val isoDate = formats.readDate(date)
    val typed = formats.readDecimal(value)

    fun submit() {
        checked = true
        if (isoDate == null || typed == null) return
        submission.run(Notice(texts.saved)) {
            state.api.savePrice(fund.id, PriceDto(isoDate, typed))
            if (price != null && price.date != isoDate) state.api.deletePrice(fund.id, price.date)
            onClose(true)
        }
    }

    fun delete(deleted: PriceDto) =
        submission.run(Notice(texts.priceDeleted) { state.api.savePrice(fund.id, deleted) }) {
            state.api.deletePrice(fund.id, deleted.date)
            onClose(true)
        }
    FormDialog(
        if (price == null) texts.addPriceTitle else texts.editPrice,
        submission,
        { onClose(false) },
        ::submit,
        fieldCodes = setOf(ErrorCodes.FUTURE_DATE, ErrorCodes.INVALID_PRICE),
        onDelete = price?.let { { delete(it) } },
    ) {
        Muted(fund.name)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(
                state,
                texts.date,
                date,
                { date = it },
                "price-date",
                Modifier.weight(1f),
                error =
                    texts.errorDate(formats.date(state.today)).takeIf { checked && isoDate == null }
                        ?: texts.errorFutureDate.takeIf { submission.code == ErrorCodes.FUTURE_DATE },
            )
            LabeledField(
                texts.value,
                value,
                { value = it },
                "price-value",
                Modifier.weight(1f),
                keyboard = KeyboardType.Decimal,
                startsFocused = true,
                error =
                    texts.errorPrice.takeIf {
                        (checked && typed == null) || submission.code == ErrorCodes.INVALID_PRICE
                    },
                onSubmit = ::submit,
            )
        }
    }
}
