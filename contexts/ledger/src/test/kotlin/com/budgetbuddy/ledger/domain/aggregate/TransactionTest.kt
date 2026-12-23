package com.budgetbuddy.ledger.domain.aggregate

import java.time.LocalDate
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryId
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
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse
import com.budgetbuddy.sharedkernel.testing.AggregateTest

class TransactionTest : AggregateTest<Transaction, TransactionEvent>(Transaction::rebuild) {
    private val id = TransactionId("lunch")
    private val ana = UserId("ana")
    private val details =
        TransactionDetails(
            AccountId("bank"),
            CategoryId("food"),
            TransactionKind.EXPENSE,
            Money(1250, Currency.EUR),
            LocalDate.of(2026, 1, 1),
            "Lunch",
        )
    private val recorded = TransactionRecorded(id, ana, details)
    private val deleted = TransactionDeleted(id, ana, details)

    private fun amount(minor: Long) = details.copy(amount = Money(minor, Currency.EUR))

    @Test
    fun `records a transaction`() =
        creating { Transaction.record(id, ana, details.copy(description = " Lunch ")).getOrElse { error("$it") } }
            .thenEvents(recorded)

    @Test
    fun `rejects amounts that are not positive or are too large, and long descriptions`() {
        for (minor in listOf(0, -1, Long.MAX_VALUE)) {
            assertEquals(Outcome.Failure(TransactionError.InvalidAmount), Transaction.record(id, ana, amount(minor)))
        }
        val long = details.copy(description = "x".repeat(201))
        assertEquals(Outcome.Failure(TransactionError.InvalidDescription), Transaction.record(id, ana, long))
    }

    @Test
    fun `an update carries the previous details`() {
        given(recorded)
            .`when` { it.update(amount(900)) }
            .thenEvents(TransactionUpdated(id, ana, details, amount(900)))
        given(recorded).`when` { it.update(details) }.thenNoEvents()
        given(recorded).`when` { it.update(amount(0)) }.thenFailure(TransactionError.InvalidAmount)
    }

    @Test
    fun `a pending one is paid or skipped, and keeps its status in an update`() {
        val pending = TransactionRecorded(id, ana, details.copy(status = TransactionStatus.PENDING))
        given(pending).`when` { it.markPaid() }.thenEvents(TransactionUpdated(id, ana, pending.details, details))
        given(pending).`when` { it.skip() }.thenEvents(TransactionDeleted(id, ana, pending.details))
        given(pending)
            .`when` { it.update(amount(900)) }
            .thenEvents(
                TransactionUpdated(id, ana, pending.details, amount(900).copy(status = TransactionStatus.PENDING)),
            )
        given(recorded).`when` { it.markPaid() }.thenNoEvents()
        given(recorded).`when` { it.skip() }.thenFailure(TransactionError.NotPending)
        given(pending, deleted).`when` { it.markPaid() }.thenFailure(TransactionError.NotFound)
        given(pending, deleted).`when` { it.skip() }.thenFailure(TransactionError.NotFound)
    }

    @Test
    fun `deleting, skipping and paying can be undone`() {
        val pending = TransactionRecorded(id, ana, details.copy(status = TransactionStatus.PENDING))
        val paid = TransactionUpdated(id, ana, pending.details, details)
        given(recorded, deleted)
            .`when` { it.restore() }
            .thenEvents(TransactionRestored(id, ana, details, TransactionOrigin.MANUAL))
        given(recorded).`when` { it.restore() }.thenNoEvents()
        given(pending, paid).`when` { it.reopen() }.thenEvents(TransactionUpdated(id, ana, details, pending.details))
        given(pending).`when` { it.reopen() }.thenNoEvents()
        given(recorded).`when` { it.reopen() }.thenFailure(TransactionError.NotPending)
        given(recorded, deleted).`when` { it.reopen() }.thenFailure(TransactionError.NotFound)
    }

    @Test
    fun `a deleted one accepts no more changes`() {
        given(recorded).`when` { it.delete() }.thenEvents(deleted)
        given(recorded, deleted).`when` { it.delete() }.thenFailure(TransactionError.NotFound)
        given(recorded, deleted).`when` { it.update(amount(1)) }.thenFailure(TransactionError.NotFound)
    }
}
