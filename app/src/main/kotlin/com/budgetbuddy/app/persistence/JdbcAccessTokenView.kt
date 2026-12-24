package com.budgetbuddy.app.persistence

import java.sql.ResultSet
import java.time.LocalDate

import com.budgetbuddy.identity.application.port.AccessTokenRecord
import com.budgetbuddy.identity.application.port.AccessTokenView
import com.budgetbuddy.identity.events.AccessScope
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.identity.events.AccessTokenIssued
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.domain.UserId

class JdbcAccessTokenView(
    private val database: Database,
) : AccessTokenView {
    override suspend fun add(event: AccessTokenIssued) {
        database.execute(
            "INSERT INTO access_tokens (token_id, user_id, name, scope, hash, issued_on) VALUES (?, ?, ?, ?, ?, ?)",
            event.accessTokenId.value,
            event.userId.value,
            event.name,
            event.scope.name,
            event.hash.value,
            event.issuedOn,
        )
    }

    override suspend fun remove(id: AccessTokenId) {
        database.execute("DELETE FROM access_tokens WHERE token_id = ?", id.value)
    }

    override suspend fun clear() {
        database.execute("TRUNCATE access_tokens")
    }

    override suspend fun of(userId: UserId): List<AccessTokenRecord> =
        database.query(
            "SELECT * FROM access_tokens WHERE user_id = ? ORDER BY number DESC",
            userId.value,
            read = ::read,
        )

    override suspend fun users(): List<UserId> =
        database.query("SELECT DISTINCT user_id FROM access_tokens") { UserId(it.getString(1)) }

    override suspend fun findByHash(hash: TokenHash): AccessTokenRecord? =
        database.query("SELECT * FROM access_tokens WHERE hash = ?", hash.value, read = ::read).singleOrNull()

    private fun read(row: ResultSet) =
        AccessTokenRecord(
            AccessTokenId(row.getString("token_id")),
            UserId(row.getString("user_id")),
            row.getString("name"),
            AccessScope.valueOf(row.getString("scope")),
            row.getObject("issued_on", LocalDate::class.java),
        )
}
