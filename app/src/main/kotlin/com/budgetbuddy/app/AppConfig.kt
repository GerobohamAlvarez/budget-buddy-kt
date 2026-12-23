package com.budgetbuddy.app

import com.budgetbuddy.platform.security.Bcrypt

/** Configuration of the backend, from environment variables. */
data class AppConfig(
    val port: Int,
    val jwtSecret: String,
    /** Origins other than its own that may call the API from a browser, as `http://localhost:8090`. */
    val allowedOrigins: List<String> = emptyList(),
    val database: DatabaseConfig? = null,
    val bcryptCost: Int = Bcrypt.DEFAULT_COST,
    /** Hosts that may be in the address of the MCP server; the rest are rejected against DNS rebinding. */
    val mcpAllowedHosts: List<String> = listOf("localhost", "127.0.0.1", "[::1]"),
) {
    override fun toString(): String = "AppConfig(port=$port, allowedOrigins=$allowedOrigins)"

    companion object {
        fun fromEnvironment(env: Map<String, String>): AppConfig =
            AppConfig(
                port = env["PORT"]?.toInt() ?: 8080,
                jwtSecret = env.required("JWT_SECRET"),
                allowedOrigins =
                    env["ALLOWED_ORIGINS"]
                        .orEmpty()
                        .split(',')
                        .map { it.trim() }
                        .filter { it.isNotEmpty() },
                database =
                    DatabaseConfig(
                        env.required("DATABASE_URL"),
                        env.required("DATABASE_USER"),
                        env.required("DATABASE_PASSWORD"),
                    ),
            )
    }
}

class DatabaseConfig(
    val url: String,
    val user: String,
    val password: String,
)

private fun Map<String, String>.required(name: String): String =
    get(name)?.takeIf { it.isNotBlank() } ?: error("Set the $name environment variable")
