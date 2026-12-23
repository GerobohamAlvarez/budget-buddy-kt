package com.budgetbuddy.ledger.domain.aggregate

import java.time.LocalDate
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.domain.policy.Amounts
import com.budgetbuddy.ledger.events.AccountArchived
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountRenamed
import com.budgetbuddy.ledger.events.AccountRestored
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse
import com.budgetbuddy.sharedkernel.testing.AggregateTest

class AccountTest : AggregateTest<Account, AccountEvent>(Account::rebuild) {
    private val id = AccountId("bank")
    private val ana = UserId("ana")
    private val today = LocalDate.of(2026, 1, 1)
    private val opened = AccountOpened(id, ana, "Bank", AccountType.BANK, Money(-500, Currency.EUR), today)

    private fun open(
        name: String,
        balance: Long = -500,
    ) = Account.open(id, ana, name, AccountType.BANK, Money(balance, Currency.EUR), today)

    @Test
    fun `opens an account, that may start in debt`() =
        creating { open(" Bank ").getOrElse { error("$it") } }.thenEvents(opened)

    @Test
    fun `rejects an empty or too long name`() {
        assertEquals(Outcome.Failure(AccountError.InvalidName), open("  "))
        assertEquals(Outcome.Failure(AccountError.InvalidName), open("x".repeat(81)))
    }

    @Test
    fun `rejects a balance beyond the limit`() =
        assertEquals(Outcome.Failure(AccountError.InvalidOpeningBalance), open("Bank", Amounts.MAX_MINOR + 1))

    @Test
    fun `archives it only with a zero balance and not in use, and restores it`() {
        val archived = AccountArchived(id, ana)
        given(opened).`when` { it.archive(0, isInUse = false) }.thenEvents(archived)
        given(opened, archived).`when` { it.archive(0, isInUse = false) }.thenNoEvents()
        given(opened).`when` { it.archive(1, isInUse = false) }.thenFailure(AccountError.BalanceNotZero)
        given(opened).`when` { it.archive(0, isInUse = true) }.thenFailure(AccountError.InUse)
        given(opened, archived).`when` { it.restore() }.thenEvents(AccountRestored(id, ana))
        given(opened).`when` { it.restore() }.thenNoEvents()
    }

    @Test
    fun `renames it, only if the name changes`() {
        given(opened).`when` { it.rename("Savings") }.thenEvents(AccountRenamed(id, ana, "Savings"))
        given(opened).`when` { it.rename("Bank ") }.thenNoEvents()
        given(opened).`when` { it.rename("") }.thenFailure(AccountError.InvalidName)
    }
}
