package com.budgetbuddy.identity.application.command

import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.sharedkernel.domain.UserId

/** Registers a user. [email] and [password] are what the user typed; the caller generates the id. */
class RegisterUserCommand(
    val userId: UserId,
    val email: String,
    val password: String,
    val name: String,
    val preferences: Preferences,
) : IdentityCommand<UserError>
