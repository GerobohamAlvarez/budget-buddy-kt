package com.budgetbuddy.budgeting

import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.budgeting.application.command.BudgetingCommand
import com.budgetbuddy.budgeting.application.command.ChangeSavingsGoalCommand
import com.budgetbuddy.budgeting.application.command.CompleteSavingsGoalCommand
import com.budgetbuddy.budgeting.application.command.CreateSavingsGoalCommand
import com.budgetbuddy.budgeting.application.command.DeleteSavingsGoalCommand
import com.budgetbuddy.budgeting.application.command.RemoveBudgetCommand
import com.budgetbuddy.budgeting.application.command.ReopenSavingsGoalCommand
import com.budgetbuddy.budgeting.application.command.SetBudgetCommand
import com.budgetbuddy.budgeting.application.port.BudgetLevel
import com.budgetbuddy.budgeting.application.port.BudgetProgress
import com.budgetbuddy.budgeting.application.port.GoalCompletion
import com.budgetbuddy.budgeting.application.query.BudgetingQuery
import com.budgetbuddy.budgeting.application.query.GetBudgetProgressQuery
import com.budgetbuddy.budgeting.application.query.GoalStatus
import com.budgetbuddy.budgeting.application.query.ListSavingsGoalsQuery
import com.budgetbuddy.budgeting.domain.aggregate.BudgetError
import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoalError
import com.budgetbuddy.budgeting.events.BudgetId
import com.budgetbuddy.budgeting.events.BudgetRemoved
import com.budgetbuddy.budgeting.events.SavingsGoalDetails
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.budgeting.module.BudgetingModule
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryCreated
import com.budgetbuddy.ledger.events.CategoryDeleted
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.Color
import com.budgetbuddy.ledger.events.TransactionDeleted
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.ledger.events.TransactionUpdated
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.ContextTest

/** Tests of the whole budgeting context: the real module on in-memory infrastructure. */
class BudgetingContextTest :
    ContextTest<BudgetingModule>(
        commands = BudgetingCommand::class,
        queries = BudgetingQuery::class,
        module = { infra ->
            BudgetingModule(infra.eventStore, infra.clock, InMemoryBudgetView(), InMemorySavingsGoalView())
        },
    ) {
    private val ana = UserId("ana")
    private val eva = UserId("eva")
    private val food = CategoryId("food")
    private val salary = CategoryId("salary")
    private val today = LocalDate.now(infra.clock)
    private val month = YearMonth.from(today)
    private val lunch = TransactionId("lunch")

    private fun euros(amount: Long) = Money(amount * 100, Currency.EUR)

    private fun details(
        amount: Long,
        status: TransactionStatus = TransactionStatus.PAID,
        date: LocalDate = today,
    ) = TransactionDetails(AccountId("bank"), food, TransactionKind.EXPENSE, euros(amount), date, "", status)

    private suspend fun publish(vararg events: DomainEvent) = infra.eventBus.publish(events.toList())

    private suspend fun setUp() {
        publish(
            CategoryCreated(food, ana, "Food", TransactionKind.EXPENSE, Color("#000000")),
            CategoryCreated(salary, ana, "Salary", TransactionKind.INCOME, Color("#000000")),
        )
    }

    private suspend fun spent(at: YearMonth = month) = ask(GetBudgetProgressQuery(ana, at)).single().spentMinor

    @Test
    fun `the progress follows the paid expenses of the month`() =
        test {
            setUp()
            assertSuccess(dispatch(SetBudgetCommand(ana, food, euros(100))))
            val pending = details(80, TransactionStatus.PENDING)
            publish(TransactionRecorded(lunch, ana, pending))
            assertEquals(0, spent())
            publish(TransactionUpdated(lunch, ana, pending, details(80)))
            val progress = ask(GetBudgetProgressQuery(ana, month)).single()
            assertEquals(BudgetProgress(food, 10_000, 8_000), progress)
            assertEquals(BudgetLevel.WARNING, progress.level)
            publish(TransactionUpdated(lunch, ana, details(80), details(101)))
            assertEquals(BudgetLevel.EXCEEDED, ask(GetBudgetProgressQuery(ana, month)).single().level)
            val next = details(20, date = today.plusMonths(1))
            publish(TransactionUpdated(lunch, ana, details(101), next))
            assertEquals(0, spent())
            assertEquals(2_000, spent(month.plusMonths(1)))
            publish(TransactionDeleted(lunch, ana, next))
            assertEquals(0, spent(month.plusMonths(1)))
        }

    @Test
    fun `a budget starts in the month it is set and ends when it is removed`() =
        test {
            setUp()
            assertSuccess(dispatch(SetBudgetCommand(ana, food, euros(100))))
            assertEquals(emptyList(), ask(GetBudgetProgressQuery(ana, month.minusMonths(1))))
            assertEquals(1, ask(GetBudgetProgressQuery(ana, month.plusYears(1))).size)
            assertSuccess(dispatch(RemoveBudgetCommand(ana, food)))
            assertEquals(emptyList(), ask(GetBudgetProgressQuery(ana, month)))
            assertFailure(BudgetError.NotFound, dispatch(RemoveBudgetCommand(ana, food)))
        }

    @Test
    fun `only for expense categories of the user`() =
        test {
            setUp()
            assertFailure(BudgetError.NotAnExpense, dispatch(SetBudgetCommand(ana, salary, euros(1))))
            assertFailure(BudgetError.CategoryNotFound, dispatch(SetBudgetCommand(eva, food, euros(1))))
            assertFailure(BudgetError.InvalidAmount, dispatch(SetBudgetCommand(ana, food, euros(0))))
            assertSuccess(dispatch(SetBudgetCommand(ana, food, euros(1))))
            assertFailure(BudgetError.NotFound, dispatch(RemoveBudgetCommand(eva, food)))
            assertEquals(emptyList(), ask(GetBudgetProgressQuery(eva, month)))
        }

    @Test
    fun `a deleted category takes its budget with it`() =
        test {
            setUp()
            assertSuccess(dispatch(SetBudgetCommand(ana, food, euros(1))))
            publish(CategoryDeleted(food, ana))
            assertEquals(emptyList(), ask(GetBudgetProgressQuery(ana, month)))
            assertPublished(BudgetRemoved(BudgetId("food"), ana, food, today.withDayOfMonth(1)))
        }

    @Test
    fun `each user has their savings goals, the nearest first`() =
        test {
            val trip = SavingsGoalDetails("Trip", euros(900), today.plusMonths(6), euros(0))
            val car = trip.copy(name = "Car", dueOn = today.plusMonths(2))
            val ids = listOf("trip", "car").map { SavingsGoalId(it) }
            val create = CreateSavingsGoalCommand(ids[0], ana, trip)
            assertSuccess(dispatch(create))
            assertFailure(SavingsGoalError.AlreadyExists, dispatch(create))
            assertSuccess(dispatch(CreateSavingsGoalCommand(ids[1], ana, car)))
            assertEquals(listOf(car, trip), ask(ListSavingsGoalsQuery(ana)).map { it.goal.details })
            assertEquals(emptyList(), ask(ListSavingsGoalsQuery(eva)))
            val linked = trip.copy(accountId = AccountId("bank"))
            assertFailure(SavingsGoalError.NotFound, dispatch(ChangeSavingsGoalCommand(ids[0], eva, linked)))
            assertSuccess(dispatch(ChangeSavingsGoalCommand(ids[0], ana, linked)))
            assertSuccess(dispatch(CompleteSavingsGoalCommand(ids[1], ana, euros(50))))
            assertEquals(
                listOf(GoalCompletion(today, euros(50)), null),
                ask(ListSavingsGoalsQuery(ana)).map { it.goal.completion },
            )
            assertSuccess(dispatch(ReopenSavingsGoalCommand(ids[1], ana)))
            assertEquals(listOf(null, null), ask(ListSavingsGoalsQuery(ana)).map { it.goal.completion })
            assertFailure(SavingsGoalError.NotFound, dispatch(DeleteSavingsGoalCommand(ids[1], eva)))
            assertSuccess(dispatch(DeleteSavingsGoalCommand(ids[1], ana)))
            assertEquals(listOf(linked), ask(ListSavingsGoalsQuery(ana)).map { it.goal.details })
        }

    @Test
    fun `a goal goes by the balance of its account, until it is completed`() =
        test {
            val trip = SavingsGoalDetails("Trip", euros(900), today.plusMonths(6), euros(100), AccountId("bank"))
            val id = SavingsGoalId("trip")
            assertSuccess(dispatch(CreateSavingsGoalCommand(id, ana, trip)))

            suspend fun goal(balance: Money) =
                ask(ListSavingsGoalsQuery(ana, mapOf(AccountId("bank") to balance.amountMinor)))
                    .single()
                    .run { listOf(savedMinor, monthlyMinor, percentage.toLong()) to status }
            assertEquals(listOf(30_000L, 10_000L, 33L) to GoalStatus.IN_PROGRESS, goal(euros(300)))
            assertEquals(listOf(90_000L, 0L, 100L) to GoalStatus.REACHED, goal(euros(900)))
            assertSuccess(dispatch(CompleteSavingsGoalCommand(id, ana, euros(900))))
            assertEquals(listOf(90_000L, 0L, 100L) to GoalStatus.COMPLETED, goal(euros(1)))
        }
}
