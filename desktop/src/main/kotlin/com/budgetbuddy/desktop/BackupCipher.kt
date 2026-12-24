package com.budgetbuddy.desktop

import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import java.util.HexFormat
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** The file cannot be opened with that key: it is of another password, or somebody or something changed the file. */
class BackupLocked : Exception("The backup does not open with this password")

/** What opens the backups made with a password. The password itself is not kept anywhere. */
class BackupKey private constructor(
    private val salt: ByteArray,
    private val rounds: Int,
    private val key: ByteArray,
) {
    /** For the settings of the app. */
    fun toText(): String = listOf(HEX.formatHex(salt), rounds, HEX.formatHex(key)).joinToString(":")

    fun encrypt(content: ByteArray): ByteArray {
        val header =
            ByteBuffer
                .allocate(HEADER_BYTES)
                .put(MARK)
                .putInt(rounds)
                .put(salt)
                .put(random(NONCE_BYTES))
                .array()
        return header + cipher(Cipher.ENCRYPT_MODE, header).doFinal(content)
    }

    /** Whether [file] was made with this key. */
    fun matches(file: ByteArray): Boolean = isEncrypted(file) && saltOf(file).contentEquals(salt)

    fun decrypt(file: ByteArray): ByteArray =
        try {
            val header = file.copyOf(HEADER_BYTES)
            cipher(Cipher.DECRYPT_MODE, header).doFinal(file, HEADER_BYTES, file.size - HEADER_BYTES)
        } catch (_: GeneralSecurityException) {
            throw BackupLocked()
        }

    private fun cipher(
        mode: Int,
        header: ByteArray,
    ) = Cipher.getInstance("AES/GCM/NoPadding").apply {
        val nonce = GCMParameterSpec(TAG_BITS, header, HEADER_BYTES - NONCE_BYTES, NONCE_BYTES)
        init(mode, SecretKeySpec(key, "AES"), nonce)
        updateAAD(header)
    }

    companion object {
        private val HEX = HexFormat.of()
        private val MARK = "BBCOPY1\n".toByteArray()
        private const val SALT_BYTES = 16
        private const val NONCE_BYTES = 12
        private const val TAG_BITS = 128
        private const val KEY_BITS = 256
        private val HEADER_BYTES = MARK.size + Int.SIZE_BYTES + SALT_BYTES + NONCE_BYTES

        /** Slow on purpose, for who tries many passwords. */
        private const val ROUNDS = 600_000

        /** A file that asks for more would only keep the computer busy. */
        private const val MAX_ROUNDS = 10_000_000

        fun create(password: String): BackupKey = derive(password, random(SALT_BYTES), ROUNDS)

        /** The key that [password] was when [file] was made. */
        fun of(
            password: String,
            file: ByteArray,
        ): BackupKey {
            val rounds = ByteBuffer.wrap(file, MARK.size, Int.SIZE_BYTES).getInt()
            if (rounds !in 1..MAX_ROUNDS) throw BackupLocked()
            return derive(password, saltOf(file), rounds)
        }

        fun ofText(text: String): BackupKey {
            val (salt, rounds, key) = text.split(':')
            return BackupKey(HEX.parseHex(salt), rounds.toInt(), HEX.parseHex(key))
        }

        fun isEncrypted(file: ByteArray): Boolean =
            file.size > HEADER_BYTES && file.copyOf(MARK.size).contentEquals(MARK)

        private fun saltOf(file: ByteArray): ByteArray {
            val start = MARK.size + Int.SIZE_BYTES
            return file.copyOfRange(start, start + SALT_BYTES)
        }

        private fun derive(
            password: String,
            salt: ByteArray,
            rounds: Int,
        ): BackupKey {
            // The same letter with an accent can be written in two ways, depending on the keyboard.
            val typed = Normalizer.normalize(password, Normalizer.Form.NFC).toCharArray()
            val key =
                SecretKeyFactory
                    .getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(PBEKeySpec(typed, salt, rounds, KEY_BITS))
            return BackupKey(salt, rounds, key.encoded)
        }

        private fun random(bytes: Int) = ByteArray(bytes).also(SecureRandom()::nextBytes)
    }
}
