package com.budgetbuddy.identity.application.handler

import com.budgetbuddy.identity.application.port.AccessTokenView
import com.budgetbuddy.identity.application.query.UsersWithAccessTokensQuery
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.UserId

/** Handles [UsersWithAccessTokensQuery]. */
class UsersWithAccessTokensHandler(
    private val view: AccessTokenView,
) : QueryHandler<UsersWithAccessTokensQuery, List<UserId>> {
    override val queryType = UsersWithAccessTokensQuery::class

    override suspend fun handle(query: UsersWithAccessTokensQuery) = view.users()
}
