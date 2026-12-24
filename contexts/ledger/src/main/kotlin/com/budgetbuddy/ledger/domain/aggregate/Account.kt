package com.budgetbuddy.ledger.domain.aggregate

import java.time.LocalDate

import com.budgetbuddy.ledger.domain.policy.Amounts
import com.budgetbuddy.ledger.domain.policy.Names
import com.budgetbuddy.ledger.events.AccountArchived
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountRenamed
import com.budgetbuddy.ledger.events.AccountRestored
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.OpeningBalanceChanged
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
// kordon:imports

/** A place where a user keeps money. Its balance is not here: it is the sum of its transactions. */
class Account private constructor() : AggregateRoot<AccountId, AccountEvent>() {
    override lateinit var id: AccountId
        private set
    lateinit var userId: UserId
        private set
    var isArchived = false
        private set
    private lateinit var name: String
    private lateinit var openingBalance: Money

    companion object {
        fun open(
            id: AccountId,
            userId: UserId,
            name: String,
            type: AccountType,
            openingBalance: Money,
            openedOn: LocalDate,
        ): Outcome<AccountError, Account> {
            val validName = Names.valid(name) ?: return Outcome.Failure(AccountError.InvalidName)
            if (!Amounts.isWithinLimits(openingBalance)) return Outcome.Failure(AccountError.InvalidOpeningBalance)
            val account = Account()
            account.record(AccountOpened(id, userId, validName, type, openingBalance, openedOn))
            return Outcome.Success(account)
        }

        fun rebuild(history: List<AccountEvent>): Account {
            val account = Account()
            account.loadFromHistory(history)
            return account
        }
    }

    fun rename(newName: String): Outcome<AccountError, Unit> {
        val validName = Names.valid(newName) ?: return Outcome.Failure(AccountError.InvalidName)
        if (validName != name) record(AccountRenamed(id, userId, validName))
        return Outcome.Success(Unit)
    }

    /** Corrects what the account had before its first transaction. An archived one stays at zero. */
    fun changeOpeningBalance(newBalance: Money): Outcome<AccountError, Unit> {
        if (isArchived) return Outcome.Failure(AccountError.Archived)
        if (!Amounts.isWithinLimits(newBalance)) return Outcome.Failure(AccountError.InvalidOpeningBalance)
        if (newBalance != openingBalance) record(OpeningBalanceChanged(id, userId, newBalance))
        return Outcome.Success(Unit)
    }

    fun archive(
        balanceMinor: Long,
        isInUse: Boolean,
    ): Outcome<AccountError, Unit> {
        if (balanceMinor != 0L) return Outcome.Failure(AccountError.BalanceNotZero)
        if (isInUse) return Outcome.Failure(AccountError.InUse)
        if (!isArchived) record(AccountArchived(id, userId))
        return Outcome.Success(Unit)
    }

    fun restore() {
        if (isArchived) record(AccountRestored(id, userId))
    }

    override fun apply(event: AccountEvent) {
        when (event) {
            is AccountOpened -> {
                id = event.accountId
                userId = event.userId
                name = event.name
                openingBalance = event.openingBalance
            }

            is AccountRenamed -> {
                name = event.name
            }

            is AccountArchived -> {
                isArchived = true
            }

            is AccountRestored -> {
                isArchived = false
            }

            is OpeningBalanceChanged -> {
                openingBalance = event.openingBalance
            }
            // kordon:apply
        }
    }
}
