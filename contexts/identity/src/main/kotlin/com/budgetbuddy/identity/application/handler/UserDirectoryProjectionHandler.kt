package com.budgetbuddy.identity.application.handler

import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.application.port.UserRecord
import com.budgetbuddy.identity.events.AboutUserChanged
import com.budgetbuddy.identity.events.PasswordSet
import com.budgetbuddy.identity.events.PreferencesChanged
import com.budgetbuddy.identity.events.ProfileUpdated
import com.budgetbuddy.identity.events.UserEvent
import com.budgetbuddy.identity.events.UserRegistered
import com.budgetbuddy.sharedkernel.application.Projection

/** Keeps the [UserDirectory] up to date with every event of a user. */
class UserDirectoryProjectionHandler(
    private val users: UserDirectory,
) : Projection<UserEvent> {
    override val name = "identity.users"
    override val eventType = UserEvent::class

    override suspend fun reset() = users.clear()

    override suspend fun handle(event: UserEvent) {
        if (event is UserRegistered) {
            users.save(UserRecord(event.userId, event.email, event.name, event.preferences))
            return
        }
        val user = users.find(event.userId) ?: return
        users.save(
            when (event) {
                is UserRegistered -> user
                is PasswordSet -> user.copy(passwordHash = event.passwordHash)
                is ProfileUpdated -> user.copy(name = event.name)
                is PreferencesChanged -> user.copy(preferences = event.preferences)
                is AboutUserChanged -> user.copy(about = event.about)
            },
        )
    }
}
