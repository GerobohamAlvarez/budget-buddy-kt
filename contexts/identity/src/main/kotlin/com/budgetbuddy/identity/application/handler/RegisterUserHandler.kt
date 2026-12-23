package com.budgetbuddy.identity.application.handler

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

import com.budgetbuddy.identity.application.command.RegisterUserCommand
import com.budgetbuddy.identity.application.port.PasswordHasher
import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.domain.aggregate.User
import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.domain.policy.CredentialsPolicy
import com.budgetbuddy.identity.domain.repository.UserRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.flatMap
import com.budgetbuddy.sharedkernel.domain.map

/** Handles [RegisterUserCommand]. One registration at a time, so an email is never registered twice. */
class RegisterUserHandler(
    private val userRepository: UserRepository,
    private val users: UserDirectory,
    private val passwordHasher: PasswordHasher,
) : CommandHandler<RegisterUserCommand, UserError> {
    override val commandType = RegisterUserCommand::class

    private val mutex = Mutex()

    override suspend fun handle(command: RegisterUserCommand): Outcome<UserError, Unit> =
        CredentialsPolicy.email(command.email).flatMap { email ->
            CredentialsPolicy.password(command.password, email).flatMap {
                val hash = passwordHasher.hash(command.password)
                mutex.withLock {
                    when {
                        users.findByEmail(email) != null -> {
                            Outcome.Failure(UserError.EmailAlreadyRegistered)
                        }

                        userRepository.load(command.userId) != null -> {
                            Outcome.Failure(UserError.AlreadyExists)
                        }

                        else -> {
                            User
                                .register(command.userId, email, hash, command.name, command.preferences)
                                .map { userRepository.save(it) }
                        }
                    }
                }
            }
        }
}
