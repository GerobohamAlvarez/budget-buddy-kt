package com.budgetbuddy.identity.domain.repository

import com.budgetbuddy.identity.domain.aggregate.AccessToken
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.sharedkernel.domain.Repository

/** Loads and saves [AccessToken] aggregates. */
interface AccessTokenRepository : Repository<AccessToken, AccessTokenId>
