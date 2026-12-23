package com.budgetbuddy.identity.domain.repository

import com.budgetbuddy.identity.domain.aggregate.User
import com.budgetbuddy.sharedkernel.domain.Repository
import com.budgetbuddy.sharedkernel.domain.UserId

/** Loads and saves [User] aggregates. */
interface UserRepository : Repository<User, UserId>
