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
) {
    /** The first day it does not work: one that was forgotten or stolen does not last forever. */
    val expiresOn: LocalDate get() = issuedOn.plusDays(VALID_DAYS)

    companion object {
        const val VALID_DAYS = 180L
    }
}

/** Read model of the tokens that are not revoked. */
interface AccessTokenView {
    suspend fun add(event: AccessTokenIssued)

    suspend fun remove(id: AccessTokenId)

    suspend fun clear()

    /** Newest first. */
    suspend fun of(userId: UserId): List<AccessTokenRecord>

    /** Those with some token, each once. */
    suspend fun users(): List<UserId>

    suspend fun findByHash(hash: TokenHash): AccessTokenRecord?
}
