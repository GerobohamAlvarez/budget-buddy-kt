package com.budgetbuddy.identity.application.handler

import com.budgetbuddy.identity.application.port.PasswordHasher
import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.application.query.VerifyCredentialsQuery
import com.budgetbuddy.identity.domain.policy.CredentialsPolicy
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId

class VerifyCredentialsHandler(
    private val users: UserDirectory,
    private val passwordHasher: PasswordHasher,
) : QueryHandler<VerifyCredentialsQuery, UserId?> {
    override val queryType = VerifyCredentialsQuery::class

    override suspend fun handle(query: VerifyCredentialsQuery): UserId? {
        val email = CredentialsPolicy.email(query.email)
        val user = if (email is Outcome.Success) users.findByEmail(email.value) else null
        val hash = user?.passwordHash
        if (hash == null) {
            // Takes as long as a real check, so the time does not reveal which emails are registered.
            passwordHasher.hash(query.password)
            return null
        }
        return if (passwordHasher.matches(query.password, hash)) user.userId else null
    }
}
