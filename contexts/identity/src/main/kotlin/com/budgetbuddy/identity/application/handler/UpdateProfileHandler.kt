package com.budgetbuddy.identity.application.handler

import com.budgetbuddy.identity.application.command.UpdateProfileCommand
import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.domain.repository.UserRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

class UpdateProfileHandler(
    private val userRepository: UserRepository,
) : CommandHandler<UpdateProfileCommand, UserError> {
    override val commandType = UpdateProfileCommand::class

    override suspend fun handle(command: UpdateProfileCommand): Outcome<UserError, Unit> {
        val user = userRepository.load(command.userId) ?: return Outcome.Failure(UserError.NotFound)
        return user.updateProfile(command.name).map { userRepository.save(user) }
    }
}
