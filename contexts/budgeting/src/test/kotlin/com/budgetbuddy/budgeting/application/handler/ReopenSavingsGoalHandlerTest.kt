package com.budgetbuddy.budgeting.application.handler

import java.time.LocalDate

import org.junit.jupiter.api.Test

import com.budgetbuddy.budgeting.application.command.ReopenSavingsGoalCommand
import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoalError
import com.budgetbuddy.budgeting.events.SavingsGoalCompleted
import com.budgetbuddy.budgeting.events.SavingsGoalCreated
import com.budgetbuddy.budgeting.events.SavingsGoalDetails
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.budgeting.events.SavingsGoalReopened
import com.budgetbuddy.budgeting.infrastructure.persistence.EventSourcedSavingsGoalRepository
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.CommandHandlerTest

/** Tests of [ReopenSavingsGoalHandler] on the in-memory event store. */
class ReopenSavingsGoalHandlerTest : CommandHandlerTest() {
    private val handler = ReopenSavingsGoalHandler(EventSourcedSavingsGoalRepository(eventStore))
    private val id = SavingsGoalId("trip")
    private val ana = UserId("ana")
    private val saved = Money(10_000, Currency.EUR)
    private val today = LocalDate.now(clock)
    private val created =
        SavingsGoalCreated(id, ana, SavingsGoalDetails("Trip", Money(90_000, Currency.EUR), today.plusMonths(6), saved))

    @Test
    fun `only its owner reopens a goal`() =
        test {
            givenStored("savings-goal-trip", created, SavingsGoalCompleted(id, ana, today, saved))
            assertFailure(SavingsGoalError.NotFound, handler.handle(ReopenSavingsGoalCommand(id, UserId("eva"))))
            assertSuccess(handler.handle(ReopenSavingsGoalCommand(id, ana)))
            assertPublishedExactly(SavingsGoalReopened(id, ana))
        }
}
