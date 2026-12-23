package com.budgetbuddy.identity.infrastructure.readmodel

import java.util.concurrent.ConcurrentHashMap

import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.application.port.UserRecord
import com.budgetbuddy.identity.events.Email
import com.budgetbuddy.sharedkernel.domain.UserId

/** [UserDirectory] in memory, for tests. */
class InMemoryUserDirectory : UserDirectory {
    private val users = ConcurrentHashMap<UserId, UserRecord>()

    override suspend fun find(userId: UserId): UserRecord? = users[userId]

    override suspend fun findByEmail(email: Email): UserRecord? = users.values.firstOrNull { it.email == email }

    override suspend fun save(user: UserRecord) {
        users[user.userId] = user
    }
}
