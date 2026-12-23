package com.budgetbuddy.platform.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** Tokens for assistants. They have so much entropy that a plain SHA-256 is enough to store them. */
object PersonalTokens {
    private const val PREFIX = "bb_"
    private const val BYTES = 32
    private val random = SecureRandom()

    fun create(): String {
        val bytes = ByteArray(BYTES).also(random::nextBytes)
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun hash(token: String): String = MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).toHexString()
}
