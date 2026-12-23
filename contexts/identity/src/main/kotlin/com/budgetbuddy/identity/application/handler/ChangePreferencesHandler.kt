package com.budgetbuddy.identity.application.handler

import com.budgetbuddy.identity.application.command.ChangePreferencesCommand
import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.domain.repository.UserRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

class ChangePreferencesHandler(
    private val userRepository: UserRepository,
    private val users: UserDirectory,
) : CommandHandler<ChangePreferencesCommand, UserError> {
    override val commandType = ChangePreferencesCommand::class

    override suspend fun handle(command: ChangePreferencesCommand): Outcome<UserError, Unit> {
        val user = userRepository.load(command.userId) ?: return Outcome.Failure(UserError.NotFound)
        val hasTransactions = users.find(command.userId)?.hasTransactions == true
        return user.changePreferences(command.preferences, hasTransactions).map { userRepository.save(user) }
    }
}
