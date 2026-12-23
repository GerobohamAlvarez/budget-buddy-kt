package com.budgetbuddy.ledger.events

import com.budgetbuddy.sharedkernel.domain.Identity

/** Identity of `Transaction`. `TransactionId()` creates a new one; `TransactionId(value)` restores a stored one. */
class TransactionId(
    value: String = Identity.generate(),
) : Identity(value)
