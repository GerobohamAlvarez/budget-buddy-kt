package com.budgetbuddy.budgeting.domain.aggregate

import java.time.LocalDate
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.budgeting.events.SavingsGoalChanged
import com.budgetbuddy.budgeting.events.SavingsGoalCompleted
import com.budgetbuddy.budgeting.events.SavingsGoalCreated
import com.budgetbuddy.budgeting.events.SavingsGoalDeleted
import com.budgetbuddy.budgeting.events.SavingsGoalDetails
import com.budgetbuddy.budgeting.events.SavingsGoalEvent
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.budgeting.events.SavingsGoalReopened
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse
import com.budgetbuddy.sharedkernel.testing.AggregateTest

class SavingsGoalTest : AggregateTest<SavingsGoal, SavingsGoalEvent>(SavingsGoal::rebuild) {
    private val id = SavingsGoalId("trip")
    private val ana = UserId("ana")
    private val today = LocalDate.of(2026, 1, 10)

    private fun euros(amount: Long) = Money(amount * 100, Currency.EUR)

    private val trip = SavingsGoalDetails("Trip", euros(900), today.plusMonths(6), euros(0))
    private val created = SavingsGoalCreated(id, ana, trip)

    @Test
    fun `is created with a name, an amount and a day to come`() {
        creating { SavingsGoal.create(id, ana, trip.copy(name = " Trip "), today).getOrElse { error("$it") } }
            .thenEvents(created)
        listOf(
            trip.copy(name = " ") to SavingsGoalError.InvalidName,
            trip.copy(name = "x".repeat(51)) to SavingsGoalError.InvalidName,
            trip.copy(target = euros(0)) to SavingsGoalError.InvalidAmount,
            trip.copy(saved = euros(-1)) to SavingsGoalError.InvalidAmount,
            trip.copy(dueOn = today.minusDays(1)) to SavingsGoalError.PastDate,
        ).forEach { (details, error) ->
            assertEquals(Outcome.Failure(error), SavingsGoal.create(id, ana, details, today))
        }
    }

    @Test
    fun `changes, also when its day has passed`() {
        val later = trip.dueOn.plusDays(1)
        val more = trip.copy(saved = euros(100))
        given(created).`when` { it.change(more, later) }.thenEvents(SavingsGoalChanged(id, ana, more))
        given(created).`when` { it.change(trip, today) }.thenEvents()
        given(created)
            .`when` { it.change(trip.copy(dueOn = later.minusDays(5)), later) }
            .thenFailure(SavingsGoalError.PastDate)
        given(created).`when` { it.change(trip.copy(name = ""), today) }.thenFailure(SavingsGoalError.InvalidName)
    }

    @Test
    fun `is completed, reached or not, and does not change until it is reopened`() {
        val completed = SavingsGoalCompleted(id, ana, today, euros(100))
        val reopened = SavingsGoalReopened(id, ana)
        val more = trip.copy(saved = euros(100))
        given(created).`when` { it.complete(euros(100), today) }.thenEvents(completed)
        given(created).`when` { it.reopen() }.thenFailure(SavingsGoalError.NotCompleted)
        given(created, completed)
            .`when` { it.complete(euros(100), today) }
            .thenFailure(SavingsGoalError.AlreadyCompleted)
        given(created, completed).`when` { it.change(more, today) }.thenFailure(SavingsGoalError.AlreadyCompleted)
        given(created, completed).`when` { it.delete() }.thenEvents(SavingsGoalDeleted(id, ana))
        given(created, completed).`when` { it.reopen() }.thenEvents(reopened)
        given(created, completed, reopened)
            .`when` { it.change(more, today) }
            .thenEvents(SavingsGoalChanged(id, ana, more))
    }

    @Test
    fun `is deleted once`() {
        val deleted = SavingsGoalDeleted(id, ana)
        given(created).`when` { it.delete() }.thenEvents(deleted)
        given(created, deleted).`when` { it.delete() }.thenFailure(SavingsGoalError.NotFound)
        given(created, deleted).`when` { it.change(trip, today) }.thenFailure(SavingsGoalError.NotFound)
    }
}
