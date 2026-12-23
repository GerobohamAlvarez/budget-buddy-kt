package com.budgetbuddy.ledger.domain.repository

import com.budgetbuddy.ledger.domain.aggregate.Account
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.domain.Repository

/** Loads and saves [Account] aggregates. */
interface AccountRepository : Repository<Account, AccountId>
