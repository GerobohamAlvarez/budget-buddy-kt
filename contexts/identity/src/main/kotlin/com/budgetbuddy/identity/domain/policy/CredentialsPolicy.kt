package com.budgetbuddy.identity.domain.policy

import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.events.Email
import com.budgetbuddy.sharedkernel.domain.Outcome

/** Rules for the email and the password a user types. */
object CredentialsPolicy {
    const val MIN_PASSWORD_LENGTH = 10
    private const val MAX_EMAIL_LENGTH = 254
    private val emailPattern = Regex("""[^\s@]+@[^\s@]+\.[^\s@]+""")

    /** The normalized email, or [UserError.InvalidEmail]. */
    fun email(typed: String): Outcome<UserError, Email> {
        val normalized = typed.trim().lowercase()
        return if (normalized.length <= MAX_EMAIL_LENGTH && emailPattern.matches(normalized)) {
            Outcome.Success(Email(normalized))
        } else {
            Outcome.Failure(UserError.InvalidEmail)
        }
    }

    fun password(
        typed: String,
        email: Email,
    ): Outcome<UserError, Unit> =
        if (typed.length < MIN_PASSWORD_LENGTH || typed.trim().lowercase() == email.value) {
            Outcome.Failure(UserError.WeakPassword)
        } else {
            Outcome.Success(Unit)
        }
}
