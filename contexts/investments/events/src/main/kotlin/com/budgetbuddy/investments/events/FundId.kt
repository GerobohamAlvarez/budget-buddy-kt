package com.budgetbuddy.investments.events

import com.budgetbuddy.sharedkernel.domain.Identity

/** Identity of `Fund`. `FundId()` creates a new one; `FundId(value)` restores a stored one. */
class FundId(
    value: String = Identity.generate(),
) : Identity(value)
