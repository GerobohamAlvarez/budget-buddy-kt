package com.budgetbuddy.platform.security

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import at.favre.lib.crypto.bcrypt.BCrypt
import at.favre.lib.crypto.bcrypt.LongPasswordStrategies

/**
 * Password hashing with bcrypt. Long passwords are hashed with SHA-512 first, because bcrypt only
 * reads 72 bytes. It is slow on purpose, so it runs outside the threads that serve requests.
 */
class Bcrypt(
    private val cost: Int = DEFAULT_COST,
) {
    private val version = BCrypt.Version.VERSION_2A
    private val longPasswords = LongPasswordStrategies.hashSha512(version)

    suspend fun hash(password: String): String =
        withContext(Dispatchers.Default) {
            BCrypt.with(longPasswords).hashToString(cost, password.toCharArray())
        }

    suspend fun matches(
        password: String,
        hash: String,
    ): Boolean =
        withContext(Dispatchers.Default) {
            BCrypt.verifyer(version, longPasswords).verify(password.toCharArray(), hash.toCharArray()).verified
        }

    companion object {
        const val DEFAULT_COST = 12
    }
}
