package com.budgetbuddy.identity.domain.aggregate

import java.time.LocalDate

import com.budgetbuddy.identity.events.AccessScope
import com.budgetbuddy.identity.events.AccessTokenEvent
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.identity.events.AccessTokenIssued
import com.budgetbuddy.identity.events.AccessTokenRevoked
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId

// kordon:imports

/** A personal token: it lasts until the user revokes it or it expires. */
class AccessToken private constructor() : AggregateRoot<AccessTokenId, AccessTokenEvent>() {
    override lateinit var id: AccessTokenId
        private set
    lateinit var userId: UserId
        private set
    private var revoked = false

    companion object {
        private const val MAX_NAME_LENGTH = 80

        fun issue(
            id: AccessTokenId,
            userId: UserId,
            name: String,
            scope: AccessScope,
            hash: TokenHash,
            today: LocalDate,
        ): Outcome<AccessTokenError, AccessToken> {
            val trimmed = name.trim()
            if (trimmed.length !in 1..MAX_NAME_LENGTH) return Outcome.Failure(AccessTokenError.InvalidName)
            val token = AccessToken()
            token.record(AccessTokenIssued(id, userId, trimmed, scope, hash, today))
            return Outcome.Success(token)
        }

        fun rebuild(history: List<AccessTokenEvent>): AccessToken {
            val token = AccessToken()
            token.loadFromHistory(history)
            return token
        }
    }

    fun revoke(): Outcome<AccessTokenError, Unit> {
        if (revoked) return Outcome.Failure(AccessTokenError.NotFound)
        record(AccessTokenRevoked(id, userId))
        return Outcome.Success(Unit)
    }

    override fun apply(event: AccessTokenEvent) {
        when (event) {
            is AccessTokenIssued -> {
                id = event.accessTokenId
                userId = event.userId
            }

            is AccessTokenRevoked -> {
                revoked = true
            }
            // kordon:apply
        }
    }
}
