package com.budgetbuddy.ledger.events

import com.budgetbuddy.sharedkernel.domain.Identity

/** Identity of `Account`. `AccountId()` creates a new one; `AccountId(value)` restores a stored one. */
class AccountId(
    value: String = Identity.generate(),
) : Identity(value)
