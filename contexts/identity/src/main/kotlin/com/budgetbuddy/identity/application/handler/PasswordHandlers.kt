package com.budgetbuddy.identity.application.handler

import java.security.MessageDigest

import com.budgetbuddy.identity.application.command.ChangePasswordCommand
import com.budgetbuddy.identity.application.port.PasswordHasher
import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.application.query.GetCredentialsVersionQuery
import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.domain.policy.CredentialsPolicy
import com.budgetbuddy.identity.domain.repository.UserRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

class ChangePasswordHandler(
    private val userRepository: UserRepository,
    private val users: UserDirectory,
    private val passwordHasher: PasswordHasher,
) : CommandHandler<ChangePasswordCommand, UserError> {
    override val commandType = ChangePasswordCommand::class

    override suspend fun handle(command: ChangePasswordCommand): Outcome<UserError, Unit> {
        val record = users.find(command.userId) ?: return Outcome.Failure(UserError.NotFound)
        val user = userRepository.load(command.userId) ?: return Outcome.Failure(UserError.NotFound)
        val currentHash = record.passwordHash
        if (currentHash == null || !passwordHasher.matches(command.currentPassword, currentHash)) {
            return Outcome.Failure(UserError.WrongPassword)
        }
        return CredentialsPolicy.password(command.newPassword, record.email).map {
            user.setPassword(passwordHasher.hash(command.newPassword))
            userRepository.save(user)
        }
    }
}

class GetCredentialsVersionHandler(
    private val users: UserDirectory,
) : QueryHandler<GetCredentialsVersionQuery, String?> {
    override val queryType = GetCredentialsVersionQuery::class

    override suspend fun handle(query: GetCredentialsVersionQuery): String? {
        val hash = users.find(query.userId)?.passwordHash ?: return null
        val digest = MessageDigest.getInstance("SHA-256").digest(hash.value.toByteArray())
        return digest.toHexString().take(VERSION_LENGTH)
    }

    private companion object {
        const val VERSION_LENGTH = 16
    }
}
