package com.budgetbuddy.ledger.domain.repository

import com.budgetbuddy.ledger.domain.aggregate.Transaction
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.sharedkernel.domain.Repository

/** Loads and saves [Transaction] aggregates. */
interface TransactionRepository : Repository<Transaction, TransactionId>
