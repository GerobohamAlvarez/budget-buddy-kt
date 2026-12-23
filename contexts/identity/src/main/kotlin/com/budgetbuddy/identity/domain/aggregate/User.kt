package com.budgetbuddy.identity.domain.aggregate

import com.budgetbuddy.identity.events.Email
import com.budgetbuddy.identity.events.PasswordHash
import com.budgetbuddy.identity.events.PasswordSet
import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.identity.events.PreferencesChanged
import com.budgetbuddy.identity.events.ProfileUpdated
import com.budgetbuddy.identity.events.UserEvent
import com.budgetbuddy.identity.events.UserRegistered
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map
// kordon:imports

/**
 * User aggregate.
 *
 * - New user: [register]. Stored user: [rebuild].
 * - Business methods check the rules and, if they hold, call [record].
 * - State changes only inside [apply].
 */
class User private constructor() : AggregateRoot<UserId, UserEvent>() {
    override lateinit var id: UserId
        private set

    private lateinit var name: String
    private lateinit var preferences: Preferences

    companion object {
        const val MAX_NAME_LENGTH = 80

        /** Creates a new user. The password was already checked with `PasswordPolicy` and hashed. */
        fun register(
            id: UserId,
            email: Email,
            passwordHash: PasswordHash,
            name: String,
            preferences: Preferences,
        ): Outcome<UserError, User> =
            validName(name).map { validName ->
                val user = User()
                user.record(UserRegistered(id, email, validName, preferences))
                user.record(PasswordSet(id, passwordHash))
                user
            }

        /** Rebuilds a stored user from its history. Records no new events. */
        fun rebuild(history: List<UserEvent>): User {
            val user = User()
            user.loadFromHistory(history)
            return user
        }

        private fun validName(name: String): Outcome<UserError, String> {
            val trimmed = name.trim()
            return if (trimmed.isEmpty() || trimmed.length > MAX_NAME_LENGTH) {
                Outcome.Failure(UserError.InvalidName)
            } else {
                Outcome.Success(trimmed)
            }
        }
    }

    fun updateProfile(newName: String): Outcome<UserError, Unit> =
        validName(newName).map { validName ->
            if (validName != name) record(ProfileUpdated(id, validName))
        }

    /** The new password was already checked with `CredentialsPolicy` and hashed. */
    fun setPassword(passwordHash: PasswordHash) = record(PasswordSet(id, passwordHash))

    /** [hasTransactions] fixes the base currency: every stored amount is in it. */
    fun changePreferences(
        newPreferences: Preferences,
        hasTransactions: Boolean,
    ): Outcome<UserError, Unit> {
        if (hasTransactions && newPreferences.baseCurrency != preferences.baseCurrency) {
            return Outcome.Failure(UserError.BaseCurrencyLocked)
        }
        if (newPreferences != preferences) record(PreferencesChanged(id, newPreferences))
        return Outcome.Success(Unit)
    }

    override fun apply(event: UserEvent) {
        when (event) {
            is UserRegistered -> {
                id = event.userId
                name = event.name
                preferences = event.preferences
            }

            is PasswordSet -> {}

            is ProfileUpdated -> {
                name = event.name
            }

            is PreferencesChanged -> {
                preferences = event.preferences
            }
            // kordon:apply
        }
    }
}
