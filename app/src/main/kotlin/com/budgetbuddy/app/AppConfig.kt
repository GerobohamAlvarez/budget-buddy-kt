package com.budgetbuddy.app

import com.budgetbuddy.platform.security.Bcrypt

/** Configuration of the backend, from environment variables. */
data class AppConfig(
    val port: Int,
    val jwtSecret: String,
    /** Origins other than its own that may call the API from a browser, as `http://localhost:8090`. */
    val allowedOrigins: List<String>,
    val bcryptCost: Int = Bcrypt.DEFAULT_COST,
) {
    override fun toString(): String = "AppConfig(port=$port, allowedOrigins=$allowedOrigins)"

    companion object {
        fun fromEnvironment(env: Map<String, String>): AppConfig =
            AppConfig(
                port = env["PORT"]?.toInt() ?: 8080,
                jwtSecret = env["JWT_SECRET"] ?: error("Set the JWT_SECRET environment variable"),
                allowedOrigins =
                    env["ALLOWED_ORIGINS"]
                        .orEmpty()
                        .split(',')
                        .map { it.trim() }
                        .filter { it.isNotEmpty() },
            )
    }
}
