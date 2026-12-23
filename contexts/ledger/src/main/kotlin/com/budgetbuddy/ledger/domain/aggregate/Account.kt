package com.budgetbuddy.ledger.domain.aggregate

import java.time.LocalDate

import com.budgetbuddy.ledger.domain.policy.Amounts
import com.budgetbuddy.ledger.domain.policy.Names
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountRenamed
import com.budgetbuddy.ledger.events.AccountType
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
    private lateinit var name: String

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

    override fun apply(event: AccountEvent) {
        when (event) {
            is AccountOpened -> {
                id = event.accountId
                userId = event.userId
                name = event.name
            }

            is AccountRenamed -> {
                name = event.name
            }
            // kordon:apply
        }
    }
}
