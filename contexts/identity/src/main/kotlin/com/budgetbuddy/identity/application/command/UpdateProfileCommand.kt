package com.budgetbuddy.identity.application.command

import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.sharedkernel.domain.UserId

data class UpdateProfileCommand(
    val userId: UserId,
    val name: String,
) : IdentityCommand<UserError>
