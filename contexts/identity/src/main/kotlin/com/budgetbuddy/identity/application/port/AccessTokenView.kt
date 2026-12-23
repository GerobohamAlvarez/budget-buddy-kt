package com.budgetbuddy.identity.application.port

import java.time.LocalDate

import com.budgetbuddy.identity.events.AccessScope
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.identity.events.AccessTokenIssued
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.sharedkernel.domain.UserId

data class AccessTokenRecord(
    val tokenId: AccessTokenId,
    val userId: UserId,
    val name: String,
    val scope: AccessScope,
    val issuedOn: LocalDate,
)

/** Read model of the tokens that are not revoked. */
interface AccessTokenView {
    suspend fun add(event: AccessTokenIssued)

    suspend fun remove(id: AccessTokenId)

    suspend fun clear()

    /** Newest first. */
    suspend fun of(userId: UserId): List<AccessTokenRecord>

    suspend fun findByHash(hash: TokenHash): AccessTokenRecord?
}
