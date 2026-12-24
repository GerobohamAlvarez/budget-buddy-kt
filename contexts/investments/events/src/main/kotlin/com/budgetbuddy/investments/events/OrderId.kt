package com.budgetbuddy.investments.events

import com.budgetbuddy.sharedkernel.domain.Identity

/** Identity of an order of a fund. `OrderId()` creates a new one; `OrderId(value)` restores a stored one. */
class OrderId(
    value: String = Identity.generate(),
) : Identity(value)
