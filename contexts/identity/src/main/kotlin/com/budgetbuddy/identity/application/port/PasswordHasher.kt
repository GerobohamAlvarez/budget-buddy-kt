package com.budgetbuddy.identity.application.port

import com.budgetbuddy.identity.events.PasswordHash

/** Hashes passwords and checks them; implemented in `platform`. */
interface PasswordHasher {
    suspend fun hash(password: String): PasswordHash

    suspend fun matches(
        password: String,
        hash: PasswordHash,
    ): Boolean
}
