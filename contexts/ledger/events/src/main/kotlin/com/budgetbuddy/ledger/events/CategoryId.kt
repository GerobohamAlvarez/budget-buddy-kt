package com.budgetbuddy.ledger.events

import com.budgetbuddy.sharedkernel.domain.Identity

/** Identity of `Category`. `CategoryId()` creates a new one; `CategoryId(value)` restores a stored one. */
class CategoryId(
    value: String = Identity.generate(),
) : Identity(value)
