package com.budgetbuddy.ledger.domain.repository

import com.budgetbuddy.ledger.domain.aggregate.Category
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.domain.Repository

/** Loads and saves [Category] aggregates. */
interface CategoryRepository : Repository<Category, CategoryId>
