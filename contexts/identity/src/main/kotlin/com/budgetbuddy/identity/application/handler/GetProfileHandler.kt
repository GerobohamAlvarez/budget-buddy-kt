package com.budgetbuddy.identity.application.handler

import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.application.query.GetProfileQuery
import com.budgetbuddy.identity.application.query.Profile
import com.budgetbuddy.sharedkernel.application.QueryHandler

class GetProfileHandler(
    private val users: UserDirectory,
) : QueryHandler<GetProfileQuery, Profile?> {
    override val queryType = GetProfileQuery::class

    override suspend fun handle(query: GetProfileQuery): Profile? =
        users.find(query.userId)?.let { user ->
            Profile(user.email.value, user.name, user.preferences, baseCurrencyLocked = user.hasTransactions)
        }
}
