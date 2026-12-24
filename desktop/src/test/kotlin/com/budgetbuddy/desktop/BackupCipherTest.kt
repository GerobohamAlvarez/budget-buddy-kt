package com.budgetbuddy.desktop

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupCipherTest {
    private val content = "Nómina 2.000 €".repeat(100).toByteArray()
    private val key = BackupKey.create("contraseña larga")
    private val file = key.encrypt(content)

    @Test
    fun `opens with the password or with the key that is kept, and with nothing else`() {
        assertTrue(BackupKey.isEncrypted(file))
        assertFalse(file.decodeToString().contains("Nómina"))
        assertContentEquals(content, BackupKey.of("contraseña larga", file).decrypt(file))
        // The same, with the ñ as an n and its tilde.
        assertContentEquals(content, BackupKey.of("contrasen\u0303a larga", file).decrypt(file))
        val kept = BackupKey.ofText(key.toText())
        assertTrue(kept.matches(file))
        assertContentEquals(content, kept.decrypt(file))
        assertFailsWith<BackupLocked> { BackupKey.of("contrasena larga", file).decrypt(file) }
        assertFalse(BackupKey.create("contraseña larga").matches(file))
        assertFalse(key.toText().contains("contraseña"))
    }

    @Test
    fun `a file that was changed or cut does not open`() {
        for (place in listOf(10, 25, 45, file.size - 1)) {
            val changed = file.copyOf().also { it[place] = (it[place] + 1).toByte() }
            assertFailsWith<BackupLocked>("$place") { key.decrypt(changed) }
        }
        assertFailsWith<BackupLocked> { key.decrypt(file.copyOf(file.size - 1)) }
        val slow = file.copyOf().also { it[8] = 0x7f }
        assertFailsWith<BackupLocked> { BackupKey.of("contraseña larga", slow) }
    }

    @Test
    fun `two backups of the same are not alike, and one without a password is known`() {
        assertFalse(file.contentEquals(key.encrypt(content)))
        assertEquals(listOf(false, false), listOf("PK a zip", "").map { BackupKey.isEncrypted(it.toByteArray()) })
    }
}
