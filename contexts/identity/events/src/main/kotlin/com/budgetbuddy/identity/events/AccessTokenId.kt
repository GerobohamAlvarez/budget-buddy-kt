package com.budgetbuddy.identity.events

import com.budgetbuddy.sharedkernel.domain.Identity

/** Identity of `AccessToken`. `AccessTokenId()` creates a new one; `AccessTokenId(value)` restores a stored one. */
class AccessTokenId(
    value: String = Identity.generate(),
) : Identity(value)
