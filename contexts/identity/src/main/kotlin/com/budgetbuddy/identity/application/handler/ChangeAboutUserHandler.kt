package com.budgetbuddy.identity.application.handler

import com.budgetbuddy.identity.application.command.ChangeAboutUserCommand
import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.domain.repository.UserRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

class ChangeAboutUserHandler(
    private val userRepository: UserRepository,
) : CommandHandler<ChangeAboutUserCommand, UserError> {
    override val commandType = ChangeAboutUserCommand::class

    override suspend fun handle(command: ChangeAboutUserCommand): Outcome<UserError, Unit> {
        val user = userRepository.load(command.userId) ?: return Outcome.Failure(UserError.NotFound)
        return user.changeAbout(command.about).map { userRepository.save(user) }
    }
}
