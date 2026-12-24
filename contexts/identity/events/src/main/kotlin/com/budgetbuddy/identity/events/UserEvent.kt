package com.budgetbuddy.identity.events

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.UserId

/** Events of `User`. */
@Serializable
sealed interface UserEvent : DomainEvent {
    val userId: UserId
}

@Serializable
@SerialName("identity.UserRegistered.v1")
data class UserRegistered(
    @Contextual override val userId: UserId,
    val email: Email,
    val name: String,
    val preferences: Preferences,
) : UserEvent

/** The user has a new password: the first one, or a change. Apart from registration so its hash stays here. */
@Serializable
@SerialName("identity.PasswordSet.v1")
data class PasswordSet(
    @Contextual override val userId: UserId,
    val passwordHash: PasswordHash,
) : UserEvent

@Serializable
@SerialName("identity.ProfileUpdated.v1")
data class ProfileUpdated(
    @Contextual override val userId: UserId,
    val name: String,
) : UserEvent

@Serializable
@SerialName("identity.PreferencesChanged.v1")
data class PreferencesChanged(
    @Contextual override val userId: UserId,
    val preferences: Preferences,
) : UserEvent

@Serializable
@SerialName("identity.AboutUserChanged.v1")
data class AboutUserChanged(
    @Contextual override val userId: UserId,
    val about: AboutUser,
) : UserEvent
