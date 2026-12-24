package com.budgetbuddy.identity

import com.budgetbuddy.identity.application.port.AccessTokenRecord
import com.budgetbuddy.identity.application.port.AccessTokenView
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.identity.events.AccessTokenIssued
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.sharedkernel.domain.UserId

class InMemoryAccessTokenView : AccessTokenView {
    private val stored = linkedMapOf<AccessTokenId, AccessTokenIssued>()

    override suspend fun add(event: AccessTokenIssued) {
        stored[event.accessTokenId] = event
    }

    override suspend fun remove(id: AccessTokenId) {
        stored -= id
    }

    override suspend fun clear() = stored.clear()

    override suspend fun of(userId: UserId) =
        stored.values
            .filter { it.userId == userId }
            .map { it.toRecord() }
            .reversed()

    override suspend fun users() = stored.values.map { it.userId }.distinct()

    override suspend fun findByHash(hash: TokenHash) = stored.values.firstOrNull { it.hash == hash }?.toRecord()

    private fun AccessTokenIssued.toRecord() = AccessTokenRecord(accessTokenId, userId, name, scope, issuedOn)
}
