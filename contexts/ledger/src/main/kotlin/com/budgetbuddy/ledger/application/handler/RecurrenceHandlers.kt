package com.budgetbuddy.ledger.application.handler

import java.time.Clock
import java.time.LocalDate
import java.util.UUID

import com.budgetbuddy.ledger.application.command.CreateRecurrenceCommand
import com.budgetbuddy.ledger.application.command.GenerateDueOccurrencesCommand
import com.budgetbuddy.ledger.application.command.RecurrenceData
import com.budgetbuddy.ledger.application.command.StopRecurrenceCommand
import com.budgetbuddy.ledger.application.command.UpdateRecurrenceCommand
import com.budgetbuddy.ledger.application.port.RecurrenceRecord
import com.budgetbuddy.ledger.application.port.RecurrenceView
import com.budgetbuddy.ledger.domain.aggregate.Recurrence
import com.budgetbuddy.ledger.domain.aggregate.RecurrenceError
import com.budgetbuddy.ledger.domain.aggregate.Transaction
import com.budgetbuddy.ledger.domain.policy.Schedule
import com.budgetbuddy.ledger.domain.repository.AccountRepository
import com.budgetbuddy.ledger.domain.repository.CategoryRepository
import com.budgetbuddy.ledger.domain.repository.RecurrenceRepository
import com.budgetbuddy.ledger.domain.repository.TransactionRepository
import com.budgetbuddy.ledger.events.OccurrencesGenerated
import com.budgetbuddy.ledger.events.RecurrenceCreated
import com.budgetbuddy.ledger.events.RecurrenceDetails
import com.budgetbuddy.ledger.events.RecurrenceEvent
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.ledger.events.RecurrenceStopped
import com.budgetbuddy.ledger.events.RecurrenceUpdated
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionOrigin
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.Projection
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.flatMap
import com.budgetbuddy.sharedkernel.domain.map

/** Checks that the account and the category of a recurrence are of its user, and completes its details. */
class RecurrenceDetailsFactory(
    private val accounts: AccountRepository,
    private val categories: CategoryRepository,
) {
    suspend fun create(
        userId: UserId,
        data: RecurrenceData,
    ): Outcome<RecurrenceError, RecurrenceDetails> {
        val account =
            accounts.loadOwned(data.accountId, userId) ?: return Outcome.Failure(RecurrenceError.AccountNotFound)
        if (account.isArchived) return Outcome.Failure(RecurrenceError.AccountArchived)
        val category =
            categories.loadOwned(data.categoryId, userId) ?: return Outcome.Failure(RecurrenceError.CategoryNotFound)
        return Outcome.Success(
            RecurrenceDetails(
                account.id,
                category.id,
                category.kind,
                data.amount,
                data.description,
                data.frequency,
                data.startsOn,
                data.endsOn,
            ),
        )
    }
}

/** Saves a recurrence with the pending transactions of its dates up to today. */
class OccurrenceGenerator(
    private val recurrences: RecurrenceRepository,
    private val transactions: TransactionRepository,
    private val clock: Clock,
) {
    suspend fun save(recurrence: Recurrence) {
        val details = recurrence.details
        recurrence.generateDue(LocalDate.now(clock)).forEach { date ->
            val occurrence =
                Transaction.record(
                    TransactionId(UUID.randomUUID().toString()),
                    recurrence.userId,
                    TransactionDetails(
                        details.accountId,
                        details.categoryId,
                        details.kind,
                        details.amount,
                        date,
                        details.description,
                        TransactionStatus.PENDING,
                    ),
                    TransactionOrigin.RECURRING,
                    recurrence.id,
                )
            // The recurrence checked the same rules, so a failure here is a bug.
            check(occurrence is Outcome.Success) { "Invalid occurrence of ${recurrence.id.value}: $occurrence" }
            transactions.save(occurrence.value)
        }
        recurrences.save(recurrence)
    }
}

class CreateRecurrenceHandler(
    private val recurrences: RecurrenceRepository,
    private val details: RecurrenceDetailsFactory,
    private val generator: OccurrenceGenerator,
    private val clock: Clock,
) : CommandHandler<CreateRecurrenceCommand, RecurrenceError> {
    override val commandType = CreateRecurrenceCommand::class

    override suspend fun handle(command: CreateRecurrenceCommand): Outcome<RecurrenceError, Unit> {
        if (recurrences.load(command.recurrenceId) != null) return Outcome.Failure(RecurrenceError.AlreadyExists)
        return details
            .create(command.userId, command.data)
            .flatMap { Recurrence.create(command.recurrenceId, command.userId, it, LocalDate.now(clock)) }
            .map { generator.save(it) }
    }
}

class UpdateRecurrenceHandler(
    private val recurrences: RecurrenceRepository,
    private val details: RecurrenceDetailsFactory,
    private val generator: OccurrenceGenerator,
) : CommandHandler<UpdateRecurrenceCommand, RecurrenceError> {
    override val commandType = UpdateRecurrenceCommand::class

    override suspend fun handle(command: UpdateRecurrenceCommand): Outcome<RecurrenceError, Unit> {
        val recurrence =
            recurrences.loadOwned(command.recurrenceId, command.userId)
                ?: return Outcome.Failure(RecurrenceError.NotFound)
        return details
            .create(command.userId, command.data)
            .flatMap { recurrence.update(it) }
            .map { generator.save(recurrence) }
    }
}

class StopRecurrenceHandler(
    private val recurrences: RecurrenceRepository,
) : CommandHandler<StopRecurrenceCommand, RecurrenceError> {
    override val commandType = StopRecurrenceCommand::class

    override suspend fun handle(command: StopRecurrenceCommand): Outcome<RecurrenceError, Unit> {
        val recurrence =
            recurrences.loadOwned(command.recurrenceId, command.userId)
                ?: return Outcome.Failure(RecurrenceError.NotFound)
        recurrence.stop()
        recurrences.save(recurrence)
        return Outcome.Success(Unit)
    }
}

class GenerateDueOccurrencesHandler(
    private val recurrences: RecurrenceRepository,
    private val view: RecurrenceView,
    private val generator: OccurrenceGenerator,
    private val clock: Clock,
) : CommandHandler<GenerateDueOccurrencesCommand, RecurrenceError> {
    override val commandType = GenerateDueOccurrencesCommand::class

    override suspend fun handle(command: GenerateDueOccurrencesCommand): Outcome<RecurrenceError, Unit> {
        val today = LocalDate.now(clock)
        view
            .of(command.userId)
            .filter { it.nextDate != null && it.nextDate <= today }
            .mapNotNull { recurrences.load(it.recurrenceId) }
            .forEach { generator.save(it) }
        return Outcome.Success(Unit)
    }
}

class RecurrenceProjectionHandler(
    private val view: RecurrenceView,
) : Projection<RecurrenceEvent> {
    override val name = "ledger.recurrences"
    override val eventType = RecurrenceEvent::class

    override suspend fun reset() = view.clear()

    override suspend fun handle(event: RecurrenceEvent) {
        when (event) {
            is RecurrenceCreated -> save(event, event.details, event.createdOn.minusDays(1))
            is RecurrenceUpdated -> stored(event)?.let { save(event, event.details, it.generatedThrough) }
            is OccurrencesGenerated -> stored(event)?.let { save(event, it.details, event.through) }
            is RecurrenceStopped -> view.remove(event.recurrenceId)
        }
    }

    private suspend fun stored(event: RecurrenceEvent) = view.find(event.recurrenceId)

    private suspend fun save(
        event: RecurrenceEvent,
        details: RecurrenceDetails,
        generatedThrough: LocalDate,
    ) {
        val next = Schedule.nextDate(details, generatedThrough.plusDays(1))
        view.save(RecurrenceRecord(event.recurrenceId, event.userId, details, generatedThrough, next))
    }
}

/** The recurrence, only if it belongs to [userId]. */
private suspend fun RecurrenceRepository.loadOwned(
    id: RecurrenceId,
    userId: UserId,
): Recurrence? = load(id)?.takeIf { it.userId == userId }
