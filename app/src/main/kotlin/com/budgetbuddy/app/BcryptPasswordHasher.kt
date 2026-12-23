package com.budgetbuddy.app

import com.budgetbuddy.identity.application.port.PasswordHasher
import com.budgetbuddy.identity.events.PasswordHash
import com.budgetbuddy.platform.security.Bcrypt

/** The [PasswordHasher] of the identity context, on the bcrypt of the platform. */
class BcryptPasswordHasher(
    private val bcrypt: Bcrypt,
) : PasswordHasher {
    override suspend fun hash(password: String): PasswordHash = PasswordHash(bcrypt.hash(password))

    override suspend fun matches(
        password: String,
        hash: PasswordHash,
    ): Boolean = bcrypt.matches(password, hash.value)
}
