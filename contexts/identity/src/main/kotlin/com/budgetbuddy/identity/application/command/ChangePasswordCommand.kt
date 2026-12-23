package com.budgetbuddy.identity.application.command

import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.sharedkernel.domain.UserId

data class ChangePasswordCommand(
    val userId: UserId,
    val currentPassword: String,
    val newPassword: String,
) : IdentityCommand<UserError> {
    override fun toString(): String = "ChangePasswordCommand(userId=$userId)"
}
