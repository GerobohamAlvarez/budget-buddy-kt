package com.budgetbuddy.identity.events

import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.ValueObject

/** Events of `AccessToken`: what an assistant uses, instead of a password, to act for a user. */
@Serializable
sealed interface AccessTokenEvent : DomainEvent {
    val accessTokenId: AccessTokenId
    val userId: UserId
}

/** Only the hash of the token is stored: nobody can read the token again. */
@Serializable
@SerialName("identity.AccessTokenIssued.v1")
data class AccessTokenIssued(
    @Contextual override val accessTokenId: AccessTokenId,
    @Contextual override val userId: UserId,
    val name: String,
    val scope: AccessScope,
    val hash: TokenHash,
    @Contextual val issuedOn: LocalDate,
) : AccessTokenEvent

@Serializable
@SerialName("identity.AccessTokenRevoked.v1")
data class AccessTokenRevoked(
    @Contextual override val accessTokenId: AccessTokenId,
    @Contextual override val userId: UserId,
) : AccessTokenEvent

enum class AccessScope : ValueObject {
    READ,
    READ_WRITE,

    /** Only the few tools to give advice, that read figures that are already worked out. */
    ADVICE,

    /** Reads, and what it would change waits until the user approves it. */
    PROPOSE,
}

@Serializable
@JvmInline
value class TokenHash(
    val value: String,
) : ValueObject
