package com.budgetbuddy.ledger.events

import com.budgetbuddy.sharedkernel.domain.Identity

/** Identity of `Recurrence`. `RecurrenceId()` creates a new one; `RecurrenceId(value)` restores a stored one. */
class RecurrenceId(
    value: String = Identity.generate(),
) : Identity(value)
