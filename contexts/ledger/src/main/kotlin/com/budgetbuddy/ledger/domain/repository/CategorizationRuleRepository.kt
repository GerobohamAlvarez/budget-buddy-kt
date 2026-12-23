package com.budgetbuddy.ledger.domain.repository

import com.budgetbuddy.ledger.domain.aggregate.CategorizationRule
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.sharedkernel.domain.Repository

/** Loads and saves [CategorizationRule] aggregates. */
interface CategorizationRuleRepository : Repository<CategorizationRule, CategorizationRuleId>
