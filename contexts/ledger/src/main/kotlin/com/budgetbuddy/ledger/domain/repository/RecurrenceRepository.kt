package com.budgetbuddy.ledger.domain.repository

import com.budgetbuddy.ledger.domain.aggregate.Recurrence
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.sharedkernel.domain.Repository

/** Loads and saves [Recurrence] aggregates. */
interface RecurrenceRepository : Repository<Recurrence, RecurrenceId>
