package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.OpenAccountCommand
import com.budgetbuddy.ledger.application.command.RenameAccountCommand
import com.budgetbuddy.ledger.domain.aggregate.Account
import com.budgetbuddy.ledger.domain.aggregate.AccountError
import com.budgetbuddy.ledger.domain.repository.AccountRepository
import com.budgetbuddy.ledger.events.AccountId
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

/** The account, only if it belongs to [userId]. */
internal suspend fun AccountRepository.loadOwned(
    id: AccountId,
    userId: UserId,
): Account? = load(id)?.takeIf { it.userId == userId }
