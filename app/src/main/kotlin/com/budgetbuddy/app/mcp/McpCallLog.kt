package com.budgetbuddy.app.mcp

import java.sql.Timestamp
import java.time.Clock
import java.time.Instant

import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.domain.UserId

data class McpCall(
    val tokenName: String,
    val tool: String,
    val calledAt: Instant,
    /** Null if it worked. */
    val errorCode: String?,
)

/** What assistants do for each user. It never stores the token nor the arguments. */
class McpCallLog(
    private val database: Database,
    private val clock: Clock,
) {
    suspend fun add(
        userId: UserId,
        tokenName: String,
        tool: String,
        errorCode: String?,
    ) {
        database.execute(
            "INSERT INTO mcp_calls (user_id, token_name, tool, called_at, error_code) VALUES (?, ?, ?, ?, ?)",
            userId.value,
            tokenName,
            tool,
            Timestamp.from(clock.instant()),
            errorCode,
        )
    }

    /** The last ones, newest first. */
    suspend fun last(
        userId: UserId,
        limit: Int = 50,
    ): List<McpCall> =
        database.query(
            "SELECT * FROM mcp_calls WHERE user_id = ? ORDER BY call_id DESC LIMIT ?",
            userId.value,
            limit,
        ) {
            McpCall(
                it.getString("token_name"),
                it.getString("tool"),
                it.getTimestamp("called_at").toInstant(),
                it.getString("error_code"),
            )
        }
}
