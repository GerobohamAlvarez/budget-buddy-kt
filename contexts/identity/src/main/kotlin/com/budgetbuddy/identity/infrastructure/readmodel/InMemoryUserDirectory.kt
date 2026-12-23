package com.budgetbuddy.identity.infrastructure.readmodel

import java.util.concurrent.ConcurrentHashMap

import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.application.port.UserRecord
import com.budgetbuddy.identity.events.Email
import com.budgetbuddy.sharedkernel.domain.UserId

/** [UserDirectory] in memory, for tests. */
class InMemoryUserDirectory : UserDirectory {
    private val users = ConcurrentHashMap<UserId, UserRecord>()
    private val marked = ConcurrentHashMap.newKeySet<UserId>()

    override suspend fun find(userId: UserId): UserRecord? = users[userId]?.marked()

    override suspend fun findByEmail(email: Email): UserRecord? =
        users.values.firstOrNull { it.email == email }?.marked()

    override suspend fun save(user: UserRecord) {
        users[user.userId] = user
    }

    override suspend fun clear() = users.clear()

    override suspend fun markWithTransactions(userId: UserId) {
        marked += userId
    }

    override suspend fun clearMarks() = marked.clear()

    private fun UserRecord.marked() = copy(hasTransactions = userId in marked)
}
