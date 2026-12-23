package com.budgetbuddy.ledger.domain.aggregate

import java.time.LocalDate
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.TransferDeleted
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.ledger.events.TransferEvent
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.ledger.events.TransferRecorded
import com.budgetbuddy.ledger.events.TransferRestored
import com.budgetbuddy.ledger.events.TransferUpdated
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse
import com.budgetbuddy.sharedkernel.testing.AggregateTest

class TransferTest : AggregateTest<Transfer, TransferEvent>(Transfer::rebuild) {
    private val id = TransferId("saving")
    private val ana = UserId("ana")
    private val details =
        TransferDetails(
            AccountId("bank"),
            AccountId("savings"),
            Money(20_000, Currency.EUR),
            LocalDate.of(2026, 1, 1),
            "Saving",
        )
    private val recorded = TransferRecorded(id, ana, details)

    private fun failure(details: TransferDetails) = Transfer.record(id, ana, details)

    @Test
    fun `records a transfer`() =
        creating { Transfer.record(id, ana, details.copy(description = " Saving ")).getOrElse { error("$it") } }
            .thenEvents(recorded)

    @Test
    fun `needs two accounts, a positive amount and a short description`() {
        assertEquals(
            Outcome.Failure(TransferError.SameAccount),
            failure(details.copy(toAccountId = details.fromAccountId)),
        )
        assertEquals(
            Outcome.Failure(TransferError.InvalidAmount),
            failure(details.copy(amount = Money(0, Currency.EUR))),
        )
        assertEquals(
            Outcome.Failure(TransferError.InvalidDescription),
            failure(details.copy(description = "x".repeat(201))),
        )
    }

    @Test
    fun `updates and deletes`() {
        val changed = details.copy(description = "More")
        given(recorded).`when` { it.update(changed) }.thenEvents(TransferUpdated(id, ana, details, changed))
        given(recorded).`when` { it.update(details) }.thenNoEvents()
        given(recorded).`when` { it.delete() }.thenEvents(TransferDeleted(id, ana, details))
    }

    @Test
    fun `a deleted one accepts no more changes`() {
        val deleted = TransferDeleted(id, ana, details)
        given(recorded, deleted).`when` { it.delete() }.thenFailure(TransferError.NotFound)
        given(recorded, deleted).`when` { it.update(details) }.thenFailure(TransferError.NotFound)
    }

    @Test
    fun `deleting can be undone`() {
        val deleted = TransferDeleted(id, ana, details)
        given(recorded, deleted).`when` { it.restore() }.thenEvents(TransferRestored(id, ana, details))
        given(recorded).`when` { it.restore() }.thenNoEvents()
    }
}
