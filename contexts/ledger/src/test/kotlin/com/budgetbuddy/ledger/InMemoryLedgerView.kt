package com.budgetbuddy.ledger

import java.time.LocalDate
import java.time.YearMonth

import com.budgetbuddy.investments.events.FundChanged
import com.budgetbuddy.investments.events.FundCreated
import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderCorrected
import com.budgetbuddy.investments.events.OrderDeleted
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.OrderRecorded
import com.budgetbuddy.investments.events.OrderSide
import com.budgetbuddy.investments.events.PriceDeleted
import com.budgetbuddy.investments.events.PricesLoaded
import com.budgetbuddy.ledger.application.port.AccountRef
import com.budgetbuddy.ledger.application.port.AccountView
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.port.DayTotal
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.MovementFilter
import com.budgetbuddy.ledger.application.port.MovementKey
import com.budgetbuddy.ledger.application.port.MovementKind
import com.budgetbuddy.ledger.application.port.MovementPage
import com.budgetbuddy.ledger.application.port.MovementView
import com.budgetbuddy.ledger.application.port.RecurrenceRecord
import com.budgetbuddy.ledger.application.port.RecurrenceView
import com.budgetbuddy.ledger.application.port.RuleRecord
import com.budgetbuddy.ledger.application.port.RuleView
import com.budgetbuddy.ledger.events.AccountArchived
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountRenamed
import com.budgetbuddy.ledger.events.AccountRestored
import com.budgetbuddy.ledger.events.CategorizationRuleCreated
import com.budgetbuddy.ledger.events.CategorizationRuleDeleted
import com.budgetbuddy.ledger.events.CategorizationRuleEvent
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.CategorizationRuleMoved
import com.budgetbuddy.ledger.events.CategoryColorChanged
import com.budgetbuddy.ledger.events.CategoryCreated
import com.budgetbuddy.ledger.events.CategoryDeleted
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.CategoryIcon
import com.budgetbuddy.ledger.events.CategoryIconChanged
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.CategoryRenamed
import com.budgetbuddy.ledger.events.OpeningBalanceChanged
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.ledger.events.StatementLine
import com.budgetbuddy.ledger.events.TransactionDeleted
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionOrigin
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.ledger.events.TransactionRestored
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.ledger.events.TransactionUpdated
import com.budgetbuddy.ledger.events.TransferDeleted
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.ledger.events.TransferEvent
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.ledger.events.TransferRecorded
import com.budgetbuddy.ledger.events.TransferRestored
import com.budgetbuddy.ledger.events.TransferUpdated
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

/** [LedgerView] in memory, to test the context without a database. */
class InMemoryLedgerView : LedgerView {
    private val accounts = mutableMapOf<AccountId, Pair<UserId, AccountView>>()
    private val categories = mutableMapOf<CategoryId, Pair<UserId, CategoryView>>()
    private val transactions = mutableMapOf<TransactionId, Pair<UserId, TransactionDetails>>()

    private val origins = mutableMapOf<TransactionId, TransactionOrigin>()

    /** The first part of each other part of a purchase. */
    private val parts = mutableMapOf<TransactionId, TransactionId>()
    private val transfers = mutableMapOf<TransferId, Pair<UserId, TransferDetails>>()

    private val orders = linkedMapOf<OrderId, Pair<UserId, OrderRecorded>>()
    private val fundNames = mutableMapOf<FundId, String>()

    /** The lines of the statements, by the movement they became. */
    private val lines = mutableMapOf<String, StatementLine>()

    /** The movements that were converted to another one, which has their line. */
    private val replaced = mutableSetOf<String>()

    override suspend fun apply(event: AccountEvent) {
        when (event) {
            is AccountOpened -> {
                accounts[event.accountId] =
                    event.userId to
                    AccountView(
                        event.accountId,
                        event.name,
                        event.type,
                        event.openingBalance.amountMinor,
                    ).withOpening(event.openingBalance)
            }

            is AccountArchived -> {
                accounts.computeIfPresent(event.accountId) { _, (user, view) -> user to view.copy(archived = true) }
            }

            is AccountRestored -> {
                accounts.computeIfPresent(event.accountId) { _, (user, view) -> user to view.copy(archived = false) }
            }

            is AccountRenamed -> {
                accounts.computeIfPresent(event.accountId) { _, (user, view) -> user to view.copy(name = event.name) }
            }

            is OpeningBalanceChanged -> {
                accounts.computeIfPresent(event.accountId) { _, (user, view) ->
                    user to view.withOpening(event.openingBalance)
                }
            }
        }
    }

    private fun AccountView.withOpening(opening: Money) =
        copy(balanceMinor = opening.amountMinor, openingBalanceMinor = opening.amountMinor)

    override suspend fun apply(event: CategoryEvent) {
        when (event) {
            is CategoryCreated -> {
                categories[event.categoryId] =
                    event.userId to
                    CategoryView(
                        event.categoryId,
                        event.name,
                        event.kind,
                        event.color.hex,
                        event.icon ?: CategoryIcon.OTHER,
                    )
            }

            is CategoryRenamed -> {
                change(event.categoryId) { it.copy(name = event.name) }
            }

            is CategoryDeleted -> {
                categories -= event.categoryId
            }

            is CategoryColorChanged -> {
                change(event.categoryId) { it.copy(color = event.color.hex) }
            }

            is CategoryIconChanged -> {
                change(event.categoryId) { it.copy(icon = event.icon) }
            }
        }
    }

    private fun change(
        id: CategoryId,
        change: (CategoryView) -> CategoryView,
    ) {
        categories.computeIfPresent(id) { _, (user, view) -> user to change(view) }
    }

    override suspend fun apply(event: TransactionEvent) {
        when (event) {
            is TransactionRecorded -> {
                transactions[event.transactionId] = event.userId to event.details
                origins[event.transactionId] = event.origin
                event.splitFrom?.let { parts[event.transactionId] = it }
                event.statementLine?.let { lines[event.transactionId.value] = it }
                event.replaced?.let { replaced += it.value }
            }

            is TransactionUpdated -> {
                transactions[event.transactionId] = event.userId to event.details
            }

            is TransactionDeleted -> {
                transactions -= event.transactionId
                parts -= event.transactionId
            }

            is TransactionRestored -> {
                transactions[event.transactionId] = event.userId to event.details
                event.splitFrom?.let { parts[event.transactionId] = it }
            }
        }
    }

    override suspend fun apply(event: FundEvent) {
        when (event) {
            is FundCreated -> {
                fundNames[event.fundId] = event.details.name
            }

            is FundChanged -> {
                fundNames[event.fundId] = event.details.name
            }

            is OrderRecorded -> {
                orders[event.orderId] = event.userId to event
            }

            is OrderCorrected -> {
                val recorded = OrderRecorded(event.fundId, event.userId, event.orderId, event.accountId, event.details)
                orders[event.orderId] = event.userId to recorded
            }

            is OrderDeleted -> {
                orders -= event.orderId
            }

            is PricesLoaded, is PriceDeleted -> {}
        }
    }

    override suspend fun clearOrders() = orders.clear()

    override suspend fun clearAccounts() = accounts.clear()

    override suspend fun clearCategories() = categories.clear()

    override suspend fun clearTransactions() = transactions.clear()

    override suspend fun clearTransfers() = transfers.clear()

    override suspend fun apply(event: TransferEvent) {
        when (event) {
            is TransferRecorded -> {
                transfers[event.transferId] = event.userId to event.details
                event.statementLine?.let { lines[event.transferId.value] = it }
                event.replaced?.let { replaced += it.value }
            }

            is TransferUpdated -> {
                transfers[event.transferId] = event.userId to event.details
            }

            is TransferRestored -> {
                transfers[event.transferId] = event.userId to event.details
            }

            is TransferDeleted -> {
                transfers -= event.transferId
            }
        }
    }

    override suspend fun accounts(userId: UserId): List<AccountView> =
        accounts.values.of(userId).sortedWith(compareBy({ it.archived }, { it.name.lowercase() })).map { account ->
            account.copy(
                balanceMinor =
                    account.balanceMinor + moves(account.accountId, paidOnly = true).sumOf { it.signedMinor },
            )
        }

    private fun moves(
        accountId: AccountId,
        paidOnly: Boolean,
        details: List<TransactionDetails> = transactions.values.map { it.second },
        counts: (TransferId) -> Boolean = { true },
    ): List<MovementKey> =
        details
            .filter { it.accountId == accountId && (!paidOnly || it.status == TransactionStatus.PAID) }
            .map {
                MovementKey(
                    it.date,
                    if (it.kind ==
                        TransactionKind.INCOME
                    ) {
                        it.amount.amountMinor
                    } else {
                        -it.amount.amountMinor
                    },
                )
            } +
            transfers.filterKeys(counts).values.map { it.second }.flatMap { transfer ->
                listOfNotNull(
                    MovementKey(transfer.date, -transfer.amount.amountMinor).takeIf {
                        transfer.fromAccountId ==
                            accountId
                    },
                    MovementKey(
                        transfer.date,
                        transfer.amount.amountMinor,
                    ).takeIf { transfer.toAccountId == accountId },
                )
            } +
            orders.values.map { it.second }.filter { it.accountId == accountId }.map { order ->
                val minor = order.details.amount.amountMinor
                MovementKey(order.details.date, if (order.details.side == OrderSide.SELL) minor else -minor)
            }

    override suspend fun categories(
        userId: UserId,
        kind: TransactionKind?,
    ): List<CategoryView> =
        categories.values
            .of(userId)
            .filter { kind == null || it.kind == kind }
            .sortedBy { it.name.lowercase() }

    override suspend fun transactionCounts(userId: UserId): Map<CategoryId, Int> =
        transactions.values
            .of(userId)
            .groupingBy { it.categoryId }
            .eachCount()

    override suspend fun transaction(
        userId: UserId,
        id: TransactionId,
    ): MovementView? = transactions[id]?.takeIf { it.first == userId }?.let { view(id, it.second) }

    override suspend fun transfer(
        userId: UserId,
        id: TransferId,
    ): MovementView? = transfers[id]?.takeIf { it.first == userId }?.let { view(id, it.second) }

    override suspend fun transactionsOf(
        userId: UserId,
        categoryId: CategoryId,
    ): List<TransactionId> =
        transactions
            .filterValues { (user, details) ->
                user == userId && details.categoryId == categoryId
            }.keys
            .toList()

    override suspend fun statementLines(
        accountId: AccountId,
        from: LocalDate,
        to: LocalDate,
    ): List<StatementLine> = (lines - replaced).values.filter { it.accountId == accountId && it.date in from..to }

    override suspend fun keysOf(
        accountId: AccountId,
        from: LocalDate,
        to: LocalDate,
    ): List<MovementKey> {
        fun unlisted(id: String) = lines[id]?.accountId != accountId
        val loose =
            transactions
                .filterKeys { it !in parts && it !in parts.values && unlisted(it.value) }
                .values
                .map { it.second }
        val purchases =
            transactions.entries
                .filter { (id, _) -> (id in parts || id in parts.values) && unlisted((parts[id] ?: id).value) }
                .groupBy({ (id, value) -> (parts[id] ?: id) to value.second.date }, { it.value.second })
                .values
                .map { all ->
                    all.first().copy(
                        amount = all.first().amount.copy(amountMinor = all.sumOf { it.amount.amountMinor }),
                    )
                }
        return moves(
            accountId,
            paidOnly = false,
            loose + purchases,
        ) { unlisted(it.value) }.filter { it.date in from..to }
    }

    override suspend fun movements(
        userId: UserId,
        filter: MovementFilter,
        limit: Int,
        offset: Int,
    ): MovementPage {
        val all =
            transactions.entries.filter { it.value.first == userId }.map { (id, value) -> view(id, value.second) } +
                transfers.entries.filter { it.value.first == userId }.map { (id, value) -> view(id, value.second) } +
                orders.values.of(userId).map(::view)
        val found = all.reversed().filter { filter.accepts(it) }.sortedByDescending { it.date }
        val paid = found.filter { it.status == TransactionStatus.PAID }
        val shown = found.drop(offset).take(limit)
        val net =
            paid.groupBy { it.date }.mapValues { (_, day) ->
                day.sumOf {
                    when (it.kind) {
                        MovementKind.INCOME -> it.amountMinor
                        MovementKind.EXPENSE -> -it.amountMinor
                        else -> 0
                    }
                }
            }
        return MovementPage(
            shown,
            found.size,
            paid.filter { it.kind == MovementKind.INCOME }.sumOf { it.amountMinor },
            paid.filter { it.kind == MovementKind.EXPENSE }.sumOf { it.amountMinor },
            shown.map { it.date }.distinct().map { DayTotal(it, net[it] ?: 0) },
        )
    }

    private fun account(id: AccountId) = AccountRef(id, accounts.getValue(id).second.name)

    private fun view(
        id: TransactionId,
        details: TransactionDetails,
    ) = MovementView(
        id.value,
        MovementKind.valueOf(details.kind.name),
        account(details.accountId),
        null,
        categories.getValue(details.categoryId).second,
        details.amount.amountMinor,
        details.date,
        details.description,
        details.status,
        origins.getValue(id),
        id in parts || id in parts.values,
    )

    private fun view(
        id: TransferId,
        details: TransferDetails,
    ) = MovementView(
        id.value,
        MovementKind.TRANSFER,
        account(details.fromAccountId),
        account(details.toAccountId),
        null,
        details.amount.amountMinor,
        details.date,
        details.description,
        origin = if (id.value in lines) TransactionOrigin.IMPORTED else TransactionOrigin.MANUAL,
    )

    private fun view(order: OrderRecorded) =
        MovementView(
            order.orderId.value,
            MovementKind.valueOf(order.details.side.name),
            account(order.accountId),
            null,
            null,
            order.details.amount.amountMinor,
            order.details.date,
            fundNames.getValue(order.fundId),
        )

    private fun MovementFilter.accepts(movement: MovementView) =
        (month == null || month == YearMonth.from(movement.date)) &&
            (from == null || movement.date >= from) &&
            (to == null || movement.date <= to) &&
            (accountId == null || accountId in listOf(movement.account.accountId, movement.transferTo?.accountId)) &&
            (categoryId == null || categoryId == movement.category?.categoryId) &&
            (kind == null || kind == movement.kind) &&
            (origin == null || origin == movement.origin) &&
            (status == null || status == movement.status) &&
            (text == null || movement.description.contains(text, ignoreCase = true))

    private fun <T> Collection<Pair<UserId, T>>.of(userId: UserId) = filter { it.first == userId }.map { it.second }
}

class InMemoryRecurrenceView : RecurrenceView {
    private val stored = linkedMapOf<RecurrenceId, RecurrenceRecord>()

    override suspend fun save(recurrence: RecurrenceRecord) {
        stored[recurrence.recurrenceId] = recurrence
    }

    override suspend fun remove(id: RecurrenceId) {
        stored -= id
    }

    override suspend fun find(id: RecurrenceId) = stored[id]

    override suspend fun clear() = stored.clear()

    override suspend fun of(userId: UserId) =
        stored.values.filter { it.userId == userId }.sortedWith(compareBy(nullsLast()) { it.nextDate })

    override suspend fun usersWithDue(today: LocalDate) =
        stored.values
            .filter { it.nextDate != null && it.nextDate!! <= today }
            .map { it.userId }
            .distinct()
}

class InMemoryRuleView : RuleView {
    private val stored = linkedMapOf<CategorizationRuleId, Pair<UserId, RuleRecord>>()

    override suspend fun apply(event: CategorizationRuleEvent) {
        val id = event.categorizationRuleId
        when (event) {
            is CategorizationRuleCreated -> {
                stored[id] = event.userId to RuleRecord(id, event.text, event.categoryId)
            }

            is CategorizationRuleMoved -> {
                stored.computeIfPresent(id) { _, (user, rule) -> user to rule.copy(categoryId = event.categoryId) }
            }

            is CategorizationRuleDeleted -> {
                stored -= id
            }
        }
    }

    override suspend fun clear() = stored.clear()

    override suspend fun of(userId: UserId) =
        stored.values
            .filter { it.first == userId }
            .map { it.second }
            .sortedBy { it.text.lowercase() }
}
