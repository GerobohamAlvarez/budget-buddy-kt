package com.budgetbuddy.reporting

import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountRenamed
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.OpeningBalanceChanged
import com.budgetbuddy.ledger.events.TransactionDeleted
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.ledger.events.TransactionUpdated
import com.budgetbuddy.reporting.application.command.ReportingCommand
import com.budgetbuddy.reporting.application.port.CategoryTotal
import com.budgetbuddy.reporting.application.port.MonthTotals
import com.budgetbuddy.reporting.application.port.PendingTotals
import com.budgetbuddy.reporting.application.query.CategoryChange
import com.budgetbuddy.reporting.application.query.CategoryComparison
import com.budgetbuddy.reporting.application.query.CompareMonthsQuery
import com.budgetbuddy.reporting.application.query.GetEvolutionQuery
import com.budgetbuddy.reporting.application.query.GetMonthlySummaryQuery
import com.budgetbuddy.reporting.application.query.GetPeriodReportQuery
import com.budgetbuddy.reporting.application.query.GetSpendingByCategoryQuery
import com.budgetbuddy.reporting.application.query.GetYearEndForecastQuery
import com.budgetbuddy.reporting.application.query.InvestedDay
import com.budgetbuddy.reporting.application.query.InvestedMonth
import com.budgetbuddy.reporting.application.query.PeriodTotals
import com.budgetbuddy.reporting.application.query.ReportingQuery
import com.budgetbuddy.reporting.domain.YearEndForecast
import com.budgetbuddy.reporting.module.ReportingModule
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map
import com.budgetbuddy.sharedkernel.testing.ContextTest

/** Tests of the whole reporting context: the real module on in-memory infrastructure. */
class ReportingContextTest :
    ContextTest<ReportingModule>(
        commands = ReportingCommand::class,
        queries = ReportingQuery::class,
        module = { infra -> ReportingModule(infra.clock, InMemoryReportView()) },
    ) {
    private val ana = UserId("ana")
    private val eva = UserId("eva")
    private val food = CategoryId("food")
    private val home = CategoryId("home")
    private val month = YearMonth.now(infra.clock)
    private var next = 0

    private suspend fun publish(vararg events: DomainEvent) = infra.eventBus.publish(events.toList())

    private fun details(
        minor: Long,
        at: YearMonth = month,
        category: CategoryId = food,
        status: TransactionStatus = TransactionStatus.PAID,
    ) = TransactionDetails(
        AccountId("bank"),
        category,
        if (minor < 0) TransactionKind.EXPENSE else TransactionKind.INCOME,
        Money(if (minor < 0) -minor else minor, Currency.EUR),
        at.atDay(1),
        "",
        status,
    )

    private fun recorded(details: TransactionDetails) = TransactionRecorded(TransactionId("t${next++}"), ana, details)

    private fun opened(
        minor: Long,
        at: YearMonth,
    ) = AccountOpened(AccountId("a${next++}"), ana, "Bank", AccountType.BANK, Money(minor, Currency.EUR), at.atDay(1))

    @Test
    fun `the summary follows every change and leaves the pending ones apart`() =
        test {
            val lunch = TransactionId("lunch")
            val pending = details(-500, status = TransactionStatus.PENDING)
            publish(
                recorded(details(3_000)),
                recorded(details(-200, month.minusMonths(1))),
                TransactionRecorded(lunch, ana, pending),
            )
            val before = ask(GetMonthlySummaryQuery(ana, month))
            assertEquals(MonthTotals(month, 3_000, 0), before.current)
            assertEquals(MonthTotals(month.minusMonths(1), 0, 200), before.previous)
            assertEquals(PendingTotals(0, 500, 1), before.pending)
            publish(TransactionUpdated(lunch, ana, pending, details(-600)))
            val after = ask(GetMonthlySummaryQuery(ana, month))
            assertEquals(600, after.current.expenseMinor)
            assertEquals(PendingTotals(), after.pending)
            publish(TransactionDeleted(lunch, ana, details(-600)))
            assertEquals(0, ask(GetMonthlySummaryQuery(ana, month)).current.expenseMinor)
            assertEquals(0, ask(GetMonthlySummaryQuery(eva, month)).current.incomeMinor)
        }

    @Test
    fun `spending by category, the largest first`() =
        test {
            publish(recorded(details(-100)), recorded(details(-300, category = home)), recorded(details(-50)))
            assertEquals(
                listOf(CategoryTotal(home, 300), CategoryTotal(food, 150)),
                ask(GetSpendingByCategoryQuery(ana, month)),
            )
            assertEquals(emptyList(), ask(GetSpendingByCategoryQuery(eva, month)))
        }

    @Test
    fun `a month is compared with the average of the earlier ones`() =
        test {
            assertNull(ask(CompareMonthsQuery(ana, month)))
            publish(recorded(details(-300, month.minusMonths(2))), recorded(details(-90, month.minusMonths(1), home)))
            publish(recorded(details(-200)))
            assertNull(ask(CompareMonthsQuery(ana, month.minusMonths(1))))
            val comparison = assertNotNull(ask(CompareMonthsQuery(ana, month)))
            assertEquals(listOf(month.minusMonths(2), month.minusMonths(1)), comparison.averagedMonths)
            assertEquals(
                listOf(CategoryComparison(food, 200, listOf(300, 0)), CategoryComparison(home, 0, listOf(0, 90))),
                comparison.categories,
            )
            assertEquals(listOf(150L, 45L), comparison.categories.map { it.averageMinor })
            assertNull(ask(CompareMonthsQuery(eva, month)))
        }

    @Test
    fun `the evolution has 12 months with savings and net worth`() =
        test {
            publish(
                opened(1_000, month),
                recorded(details(500, month.minusMonths(20))),
                recorded(details(300, month.minusMonths(1))),
                recorded(details(-100)),
            )
            val points = ask(GetEvolutionQuery(ana, month))
            assertEquals(12, points.size)
            assertEquals(month.minusMonths(11), points.first().totals.month)
            assertEquals(listOf(0L, 300L, 200L), points.takeLast(3).map { it.savedMinor })
            assertEquals(listOf(1_500L, 1_800L, 1_700L), points.takeLast(3).map { it.netWorthMinor })
        }

    @Test
    fun `the funds are part of the net worth, and buying them changes nothing`() =
        test {
            publish(opened(1_000, month.minusMonths(6)))
            val before = month.minusMonths(1)
            val invested =
                listOf(
                    InvestedMonth(month.minusMonths(2), 400, 400, 0),
                    InvestedMonth(before, 450, 400, 0),
                    InvestedMonth(month, 250, 200, 30),
                )
            val points = ask(GetEvolutionQuery(ana, month.plusMonths(1), invested))
            assertEquals(listOf(1_000L, 1_000L, 1_050L, 1_080L, 1_080L), points.takeLast(5).map { it.netWorthMinor })
            assertEquals(listOf(null, 400L, 450L, 250L, 250L), points.takeLast(5).map { it.invested?.valueMinor })
            assertEquals(0, points.last().savedMinor)
            val forecast = assertNotNull(ask(GetYearEndForecastQuery(ana, invested)))
            assertEquals(1_030, forecast.todayMinor)
            assertEquals(setOf(1_000L), forecast.history.map { it.balanceMinor }.toSet())
        }

    @Test
    fun `the forecast needs three closed months`() =
        test {
            assertNull(ask(GetYearEndForecastQuery(ana)))
            publish(opened(1_000, month.minusMonths(2)))
            assertNull(ask(GetYearEndForecastQuery(ana)))
            publish(recorded(details(100, month.minusMonths(3))))
            assertEquals(3, ask(GetYearEndForecastQuery(ana))?.history?.size)
            assertNull(ask(GetYearEndForecastQuery(eva)))
        }

    @Test
    fun `the forecast adds the trend to the balance of today, and opening an account is not saving`() =
        test {
            publish(opened(10_000, month.minusMonths(6)))
            (1L..6L).forEach { publish(recorded(details(100, month.minusMonths(it)))) }
            publish(recorded(details(-50)), opened(5_000, month.minusMonths(1)))
            val forecast = assertNotNull(ask(GetYearEndForecastQuery(ana)))
            assertEquals(100, forecast.monthlySavingMinor)
            assertEquals(15_550, forecast.todayMinor)
            assertEquals(15_550 + 100 * YearEndForecast.monthsLeft(month), forecast.targetMinor)
            assertEquals(15_100, forecast.history.first().balanceMinor)
        }

    @Test
    fun `a corrected opening balance counts in every month, instead of the first one`() =
        test {
            val account = opened(1_000, month)
            publish(account, OpeningBalanceChanged(account.accountId, ana, Money(-500, Currency.EUR)))
            publish(AccountRenamed(account.accountId, ana, "Other"))
            assertEquals(setOf(-500L), ask(GetEvolutionQuery(ana, month)).map { it.netWorthMinor }.toSet())
        }

    @Test
    fun `a period has its totals, its months and its net worth, against another one`() =
        test {
            val today = LocalDate.now(infra.clock)
            val start = month.minusMonths(14)
            publish(
                opened(1_000, month),
                recorded(details(500, start)),
                recorded(details(-200, month.minusMonths(12))),
                recorded(details(-300, month.minusMonths(1), home)),
                recorded(details(-100)),
                recorded(details(-900, status = TransactionStatus.PENDING)),
            )
            val from = month.minusMonths(1).atDay(1)
            val against = month.minusMonths(13).atDay(1)..month.minusMonths(12).atEndOfMonth()
            val report = ask(GetPeriodReportQuery(ana, from, today.plusYears(1), against))
            assertEquals(from to today, report.from to report.to)
            assertEquals(PeriodTotals(0, 400), report.current)
            assertEquals(PeriodTotals(0, 200), report.previous)
            assertEquals(listOf(CategoryChange(home, 300, 0), CategoryChange(food, 100, 200)), report.spending)
            assertEquals(listOf(300L, 100L), report.months.map { it.expenseMinor })
            assertEquals(from.minusDays(1) to 1_300L, report.worth.first().run { day to netWorthMinor })
            assertEquals(today to 900L, report.worth.last().run { day to netWorthMinor })

            val all = ask(GetPeriodReportQuery(ana, null, today))
            assertEquals(start.atDay(1), all.from)
            assertEquals(15, all.months.size)
            assertEquals(PeriodTotals(500, 600), all.current)
            assertEquals(listOf(1_000L, 1_500L), all.worth.take(2).map { it.netWorthMinor })
            val early = start.minusMonths(3).atDay(1)..start.atDay(1)
            assertNull(ask(GetPeriodReportQuery(ana, from, today, early)).previous)
        }

    @Test
    fun `the funds count in the net worth of a period, and who has nothing gets an empty one`() =
        test {
            val today = LocalDate.now(infra.clock)
            publish(opened(1_000, month.minusMonths(6)))
            val invested =
                listOf(
                    InvestedDay(today.minusDays(3), 400, 400, 0),
                    InvestedDay(today.minusDays(1), 450, 400, 0),
                    InvestedDay(today, 250, 200, 30),
                )
            val report = ask(GetPeriodReportQuery(ana, today.minusDays(3), today, invested = invested))
            assertEquals(listOf(1_000L, 1_000L, 1_000L, 1_050L, 1_080L), report.worth.map { it.netWorthMinor })
            assertEquals(listOf(null, 400L, 400L, 450L, 250L), report.worth.map { it.invested?.valueMinor })
            val nothing = ask(GetPeriodReportQuery(eva, null, today))
            assertEquals(today to today, nothing.from to nothing.to)
            assertEquals(setOf(0L), nothing.worth.map { it.netWorthMinor }.toSet())
        }
}
