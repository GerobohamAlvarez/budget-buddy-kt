package com.budgetbuddy.ledger.application.command

import java.time.LocalDate

import com.budgetbuddy.ledger.domain.aggregate.RecurrenceError
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.Frequency
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

/** What the user fills in. The kind, expense or income, is the one of the category. */
data class RecurrenceData(
    val accountId: AccountId,
    val categoryId: CategoryId,
    val amount: Money,
    val description: String,
    val frequency: Frequency,
    val startsOn: LocalDate,
    val endsOn: LocalDate?,
)

data class CreateRecurrenceCommand(
    val recurrenceId: RecurrenceId,
    val userId: UserId,
    val data: RecurrenceData,
) : LedgerCommand<RecurrenceError>

/** Only changes the occurrences not generated yet. */
data class UpdateRecurrenceCommand(
    val recurrenceId: RecurrenceId,
    val userId: UserId,
    val data: RecurrenceData,
) : LedgerCommand<RecurrenceError>

data class StopRecurrenceCommand(
    val recurrenceId: RecurrenceId,
    val userId: UserId,
) : LedgerCommand<RecurrenceError>

/** Records a pending transaction for each date up to today that has none. */
data class GenerateDueOccurrencesCommand(
    val userId: UserId,
) : LedgerCommand<RecurrenceError>
