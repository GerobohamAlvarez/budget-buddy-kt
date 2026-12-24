package com.budgetbuddy.investments.domain.repository

import com.budgetbuddy.investments.domain.aggregate.Fund
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.sharedkernel.domain.Repository

/** Loads and saves [Fund] aggregates. */
interface FundRepository : Repository<Fund, FundId>
