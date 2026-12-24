package com.budgetbuddy.identity.application.query

import com.budgetbuddy.identity.events.AboutUser
import com.budgetbuddy.sharedkernel.domain.UserId

/** Null if the user does not exist. */
data class GetAboutUserQuery(
    val userId: UserId,
) : IdentityQuery<AboutUser?>
