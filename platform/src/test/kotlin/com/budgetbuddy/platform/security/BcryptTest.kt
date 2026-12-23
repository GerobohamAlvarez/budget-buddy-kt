package com.budgetbuddy.platform.security

import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

import org.junit.jupiter.api.Test

class BcryptTest {
    private val bcrypt = Bcrypt(cost = 4)

    @Test
    fun `matches only the same password`() =
        runTest {
            val hash = bcrypt.hash("contraseña larga")
            assertTrue(bcrypt.matches("contraseña larga", hash))
            assertFalse(bcrypt.matches("contrasena larga", hash))
            assertNotEquals(hash, bcrypt.hash("contraseña larga"))
        }

    @Test
    fun `tells apart long passwords that share their first 72 bytes`() =
        runTest {
            val start = "a".repeat(80)
            assertFalse(bcrypt.matches(start + "2", bcrypt.hash(start + "1")))
        }
}
