package com.budgetbuddy.ledger.events

import com.budgetbuddy.sharedkernel.domain.Identity

/** Identity of `CategorizationRule`. `CategorizationRuleId()` creates a new one; `CategorizationRuleId(value)` restores a stored one. */
class CategorizationRuleId(
    value: String = Identity.generate(),
) : Identity(value)
