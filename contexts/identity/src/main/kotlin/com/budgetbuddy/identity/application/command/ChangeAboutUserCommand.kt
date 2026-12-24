package com.budgetbuddy.identity.application.command

import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.events.AboutUser
import com.budgetbuddy.sharedkernel.domain.UserId

data class ChangeAboutUserCommand(
    val userId: UserId,
    val about: AboutUser,
) : IdentityCommand<UserError>
