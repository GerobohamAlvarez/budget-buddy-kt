package com.budgetbuddy.identity.application.port

import com.budgetbuddy.identity.events.AboutUser
import com.budgetbuddy.identity.events.Email
import com.budgetbuddy.identity.events.PasswordHash
import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.sharedkernel.domain.UserId

/** A user as the queries need it. */
data class UserRecord(
    val userId: UserId,
    val email: Email,
    val name: String,
    val preferences: Preferences,
    val passwordHash: PasswordHash? = null,
    val hasTransactions: Boolean = false,
    val about: AboutUser = AboutUser(),
)

/** Read model of users, by id and by email. */
interface UserDirectory {
    suspend fun find(userId: UserId): UserRecord?

    suspend fun findByEmail(email: Email): UserRecord?

    /** Adds the user, or replaces the one with the same id. */
    suspend fun save(user: UserRecord)

    suspend fun clear()

    /** From now on [UserRecord.hasTransactions] is true for the user. [save] does not change it. */
    suspend fun markWithTransactions(userId: UserId)

    suspend fun clearMarks()
}
