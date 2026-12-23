package com.budgetbuddy.identity.application.query

import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.sharedkernel.domain.UserId

data class GetProfileQuery(
    val userId: UserId,
) : IdentityQuery<Profile?>

data class Profile(
    val email: String,
    val name: String,
    val preferences: Preferences,
    /** True once the user has transactions. */
    val baseCurrencyLocked: Boolean,
)
