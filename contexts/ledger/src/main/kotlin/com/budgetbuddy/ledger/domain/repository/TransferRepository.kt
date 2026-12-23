package com.budgetbuddy.ledger.domain.repository

import com.budgetbuddy.ledger.domain.aggregate.Transfer
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.Repository

/** Loads and saves [Transfer] aggregates. */
interface TransferRepository : Repository<Transfer, TransferId>
