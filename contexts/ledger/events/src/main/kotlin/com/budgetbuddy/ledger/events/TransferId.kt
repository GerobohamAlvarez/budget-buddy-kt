package com.budgetbuddy.ledger.events

import com.budgetbuddy.sharedkernel.domain.Identity

/** Identity of `Transfer`. `TransferId()` creates a new one; `TransferId(value)` restores a stored one. */
class TransferId(
    value: String = Identity.generate(),
) : Identity(value)
