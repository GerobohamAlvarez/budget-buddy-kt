package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.ArchiveAccountCommand
import com.budgetbuddy.ledger.application.command.OpenAccountCommand
import com.budgetbuddy.ledger.application.command.RenameAccountCommand
import com.budgetbuddy.ledger.application.command.RestoreAccountCommand
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.MovementFilter
import com.budgetbuddy.ledger.application.port.RecurrenceView
import com.budgetbuddy.ledger.domain.aggregate.Account
import com.budgetbuddy.ledger.domain.aggregate.AccountError
import com.budgetbuddy.ledger.domain.repository.AccountRepository
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map

class OpenAccountHandler(
    private val accounts: AccountRepository,
) : CommandHandler<OpenAccountCommand, AccountError> {
    override val commandType = OpenAccountCommand::class

    override suspend fun handle(command: OpenAccountCommand): Outcome<AccountError, Unit> {
        if (accounts.load(command.accountId) != null) return Outcome.Failure(AccountError.AlreadyExists)
        return Account
            .open(
                command.accountId,
                command.userId,
                command.name,
                command.type,
                command.openingBalance,
                command.openedOn,
            ).map { accounts.save(it) }
    }
}

class RenameAccountHandler(
    private val accounts: AccountRepository,
) : CommandHandler<RenameAccountCommand, AccountError> {
    override val commandType = RenameAccountCommand::class

    override suspend fun handle(command: RenameAccountCommand): Outcome<AccountError, Unit> {
        val account =
            accounts.loadOwned(command.accountId, command.userId)
                ?: return Outcome.Failure(AccountError.NotFound)
        return account.rename(command.name).map { accounts.save(account) }
    }
}

/** Archives an account with a zero balance that nothing uses any more. */
class ArchiveAccountHandler(
    private val accounts: AccountRepository,
    private val view: LedgerView,
    private val recurrences: RecurrenceView,
) : CommandHandler<ArchiveAccountCommand, AccountError> {
    override val commandType = ArchiveAccountCommand::class

    override suspend fun handle(command: ArchiveAccountCommand): Outcome<AccountError, Unit> {
        val account =
            accounts.loadOwned(command.accountId, command.userId)
                ?: return Outcome.Failure(AccountError.NotFound)
        val balance = view.accounts(command.userId).first { it.accountId == account.id }.balanceMinor
        return account.archive(balance, isInUse(account)).map { accounts.save(account) }
    }

    private suspend fun isInUse(account: Account): Boolean {
        val pending = MovementFilter(accountId = account.id, status = TransactionStatus.PENDING)
        return view.movements(account.userId, pending, limit = 1, offset = 0).total > 0 ||
            recurrences.of(account.userId).any { it.details.accountId == account.id && it.nextDate != null }
    }
}

class RestoreAccountHandler(
    private val accounts: AccountRepository,
) : CommandHandler<RestoreAccountCommand, AccountError> {
    override val commandType = RestoreAccountCommand::class

    override suspend fun handle(command: RestoreAccountCommand): Outcome<AccountError, Unit> {
        val account =
            accounts.loadOwned(command.accountId, command.userId)
                ?: return Outcome.Failure(AccountError.NotFound)
        account.restore()
        accounts.save(account)
        return Outcome.Success(Unit)
    }
}

/** The account, only if it belongs to [userId]. */
internal suspend fun AccountRepository.loadOwned(
    id: AccountId,
    userId: UserId,
): Account? = load(id)?.takeIf { it.userId == userId }
