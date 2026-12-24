package com.budgetbuddy.identity.application.handler

import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.application.query.GetAboutUserQuery
import com.budgetbuddy.identity.events.AboutUser
import com.budgetbuddy.sharedkernel.application.QueryHandler

/** Handles [GetAboutUserQuery]. */
class GetAboutUserHandler(
    private val users: UserDirectory,
) : QueryHandler<GetAboutUserQuery, AboutUser?> {
    override val queryType = GetAboutUserQuery::class

    override suspend fun handle(query: GetAboutUserQuery): AboutUser? = users.find(query.userId)?.about
}
