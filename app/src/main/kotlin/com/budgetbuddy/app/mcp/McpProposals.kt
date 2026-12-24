package com.budgetbuddy.app.mcp

import java.sql.ResultSet
import java.sql.Timestamp
import java.time.Clock
import java.time.Instant
import java.util.UUID
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.app.http.invalidRequest
import com.budgetbuddy.app.http.unprocessable
import com.budgetbuddy.identity.application.port.AccessTokenRecord
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.domain.UserId

/** A call of a tool that waits for the user. */
data class McpProposal(
    val id: String,
    val tokenName: String,
    val tool: String,
    val arguments: JsonObject,
    val proposedAt: Instant,
)

/** The changes that assistants propose. They are not part of the backups: what is not approved is not data. */
class McpProposals(
    private val database: Database,
    private val clock: Clock,
) {
    /** Runs [block] and undoes all it did in the database: it says if a change is possible, and what it would answer. */
    suspend fun <T> tryOut(block: suspend () -> T): T =
        try {
            database.transaction { throw Undone(block()) }
        } catch (undone: Undone) {
            @Suppress("UNCHECKED_CAST")
            undone.result as T
        }

    suspend fun <T> atOnce(block: suspend () -> T): T = database.transaction { block() }

    /** Returns its id, or that of the same one if it already waits. */
    suspend fun add(
        access: AccessTokenRecord,
        tool: String,
        arguments: JsonObject,
    ): String {
        val text = arguments.toString()
        if (text.length > MAX_LENGTH) throw invalidRequest("The proposal is too long: divide it")
        val waiting = of(access.userId)
        waiting.firstOrNull { it.tool == tool && it.arguments == arguments }?.let { return it.id }
        if (waiting.size >= MAX_WAITING) {
            throw unprocessable(ErrorCodes.TOO_MANY_PROPOSALS, "The user has to look at the others first")
        }
        val id = UUID.randomUUID().toString()
        database.execute(
            "INSERT INTO mcp_proposals (proposal_id, user_id, token_id, token_name, tool, arguments, proposed_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)",
            id,
            access.userId.value,
            access.tokenId.value,
            access.name,
            tool,
            text,
            Timestamp.from(clock.instant()),
        )
        return id
    }

    /** Oldest first. */
    suspend fun of(userId: UserId): List<McpProposal> =
        database.query(
            "SELECT * FROM mcp_proposals WHERE user_id = ? ORDER BY proposed_at, proposal_id",
            userId.value,
            read = ::read,
        )

    /** Removes the proposal and returns it, only once; null if the user has no such one. */
    suspend fun take(
        userId: UserId,
        id: String,
    ): McpProposal? =
        database
            .query(
                "DELETE FROM mcp_proposals WHERE user_id = ? AND proposal_id = ? RETURNING *",
                userId.value,
                id,
                read = ::read,
            ).firstOrNull()

    /** Those of a token that is revoked: its assistant is no longer trusted. */
    suspend fun removeOf(
        userId: UserId,
        tokenId: String,
    ) {
        database.execute("DELETE FROM mcp_proposals WHERE user_id = ? AND token_id = ?", userId.value, tokenId)
    }

    suspend fun removeAll(userId: UserId) {
        database.execute("DELETE FROM mcp_proposals WHERE user_id = ?", userId.value)
    }

    private fun read(row: ResultSet) =
        McpProposal(
            row.getString("proposal_id"),
            row.getString("token_name"),
            row.getString("tool"),
            Json.parseToJsonElement(row.getString("arguments")).jsonObject,
            row.getTimestamp("proposed_at").toInstant(),
        )

    /** Only to leave the transaction. */
    private class Undone(
        val result: Any?,
    ) : Exception(null, null, false, false)

    private companion object {
        const val MAX_WAITING = 50
        const val MAX_LENGTH = 20_000
    }
}
