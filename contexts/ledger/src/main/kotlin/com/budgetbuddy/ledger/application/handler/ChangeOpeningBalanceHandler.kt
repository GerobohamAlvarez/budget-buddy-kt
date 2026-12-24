package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.ChangeOpeningBalanceCommand
import com.budgetbuddy.ledger.domain.aggregate.AccountError
import com.budgetbuddy.ledger.domain.repository.AccountRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

class ChangeOpeningBalanceHandler(
    private val accounts: AccountRepository,
) : CommandHandler<ChangeOpeningBalanceCommand, AccountError> {
    override val commandType = ChangeOpeningBalanceCommand::class

    override suspend fun handle(command: ChangeOpeningBalanceCommand): Outcome<AccountError, Unit> {
        val account =
            accounts.loadOwned(command.accountId, command.userId)
                ?: return Outcome.Failure(AccountError.NotFound)
        return account.changeOpeningBalance(command.openingBalance).map { accounts.save(account) }
    }
}
