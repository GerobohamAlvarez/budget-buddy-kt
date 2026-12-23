package com.budgetbuddy.identity.application.command

import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.sharedkernel.domain.UserId

data class ChangePreferencesCommand(
    val userId: UserId,
    val preferences: Preferences,
) : IdentityCommand<UserError>
