package com.budgetbuddy.ledger.application.handler

import java.time.LocalDate

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.application.command.ChangeOpeningBalanceCommand
import com.budgetbuddy.ledger.domain.aggregate.AccountError
import com.budgetbuddy.ledger.domain.policy.Amounts
import com.budgetbuddy.ledger.events.AccountArchived
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.OpeningBalanceChanged
import com.budgetbuddy.ledger.infrastructure.persistence.EventSourcedAccountRepository
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.CommandHandlerTest

class ChangeOpeningBalanceHandlerTest : CommandHandlerTest() {
    private val handler = ChangeOpeningBalanceHandler(EventSourcedAccountRepository(eventStore))
    private val ana = UserId("ana")
    private val bank = AccountId("bank")

    private fun euros(minor: Long) = Money(minor, Currency.EUR)

    private val opened = AccountOpened(bank, ana, "Bank", AccountType.BANK, euros(0), LocalDate.of(2026, 1, 1))

    @Test
    fun `changes what the account started with, only if it is another amount`() =
        test {
            givenStored("account-bank", opened)
            assertSuccess(handler.handle(ChangeOpeningBalanceCommand(bank, ana, euros(0))))
            assertSuccess(handler.handle(ChangeOpeningBalanceCommand(bank, ana, euros(-5_000))))
            assertPublished(OpeningBalanceChanged(bank, ana, euros(-5_000)))
        }

    @Test
    fun `not of another user, nor too large, nor archived`() =
        test {
            givenStored("account-bank", opened)
            val tooLarge = euros(Amounts.MAX_MINOR + 1)
            assertFailure(
                AccountError.NotFound,
                handler.handle(ChangeOpeningBalanceCommand(bank, UserId("eva"), euros(1))),
            )
            assertFailure(
                AccountError.InvalidOpeningBalance,
                handler.handle(ChangeOpeningBalanceCommand(bank, ana, tooLarge)),
            )
            val old = AccountId("old")
            givenStored("account-old", opened.copy(accountId = old), AccountArchived(old, ana))
            assertFailure(AccountError.Archived, handler.handle(ChangeOpeningBalanceCommand(old, ana, euros(1))))
        }
}
