package com.budgetbuddy.desktop

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

import com.budgetbuddy.app.Backend
import com.budgetbuddy.frontend.BackupInfo
import com.budgetbuddy.frontend.BackupKind
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.platform.database.DatabaseBackup

/** The backups in [folder], one file each, with their moment and kind in the name. With a [key] they are encrypted. */
class BackupFiles(
    private val folder: () -> File,
    private val clock: Clock,
    private val key: () -> BackupKey? = { null },
) {
    /** The newest first. Files with another name are not ours. */
    fun all(): List<BackupInfo> =
        folder()
            .listFiles()
            .orEmpty()
            .mapNotNull { file ->
                val (moment, kind, type) = NAME.matchEntire(file.name)?.destructured ?: return@mapNotNull null
                val known = BackupKind.entries.firstOrNull { it.fileName == kind } ?: return@mapNotNull null
                BackupInfo(
                    file.path,
                    LocalDateTime.parse(moment, MOMENT).toString().take(MINUTES),
                    known,
                    type == ENCRYPTED,
                )
            }.sortedByDescending { File(it.path).name }

    suspend fun save(
        database: Database,
        kind: BackupKind,
    ) {
        val folder = folder()
        check(folder.isDirectory || folder.mkdirs()) { "$folder is not there" }
        val key = key()
        val type = if (key == null) PLAIN else ENCRYPTED
        val name = "budget-buddy-${LocalDateTime.now(clock).format(MOMENT)}-${kind.fileName}.$type"
        val unfinished = File(folder, "$name.new")
        try {
            unfinished.outputStream().use {
                if (key == null) {
                    DatabaseBackup(database).write(it)
                } else {
                    val content = ByteArrayOutputStream()
                    DatabaseBackup(database).write(content)
                    it.write(key.encrypt(content.toByteArray()))
                }
                it.fd.sync()
            }
            Files.move(unfinished.toPath(), File(folder, name).toPath(), StandardCopyOption.ATOMIC_MOVE)
        } finally {
            unfinished.delete()
        }
        // Only the automatic ones are thrown away: the rest were made on purpose or before something risky.
        all().filter { it.kind == BackupKind.DAILY }.drop(DAYS_KEPT).forEach { File(it.path).delete() }
    }

    /** One each day there is something to keep. */
    suspend fun saveDaily(database: Database) {
        val today = LocalDateTime.now(clock).toLocalDate().toString()
        val saved = all().any { it.kind == BackupKind.DAILY && it.takenAt.startsWith(today) }
        if (!saved && !DatabaseBackup(database).isEmpty()) save(database, BackupKind.DAILY)
    }

    /** Whether [file] only opens with a password that this computer does not have. */
    fun needsPassword(file: File): Boolean {
        val content = file.readBytes()
        return BackupKey.isEncrypted(content) && key()?.matches(content) != true
    }

    /** The zip in [file]. The [password] is only for one that [needsPassword]. */
    private fun open(
        file: File,
        password: String?,
    ): ByteArray {
        val content = file.readBytes()
        if (!BackupKey.isEncrypted(content)) return content
        val known = key()?.takeIf { it.matches(content) }
        val key = known ?: BackupKey.of(password ?: throw BackupLocked(), content)
        return key.decrypt(content)
    }

    /** All of it or nothing. What there was is kept in another backup. No token works after it. */
    suspend fun restore(
        file: File,
        database: Database,
        backend: Backend,
        password: String? = null,
    ) {
        val content = open(file, password)
        if (!DatabaseBackup(database).isEmpty()) save(database, BackupKind.BEFORE_RESTORE)
        database.transaction {
            DatabaseBackup(database).restore(content.inputStream())
            backend.start()
            backend.revokeAccessTokens()
        }
        backend.generateDueOccurrences()
    }

    private companion object {
        const val DAYS_KEPT = 30
        const val MINUTES = 16
        const val PLAIN = "zip"
        const val ENCRYPTED = "bbcopy"
        val MOMENT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")
        val NAME = Regex("""budget-buddy-(\d{4}-\d{2}-\d{2}-\d{6})-([a-z-]+)\.($PLAIN|$ENCRYPTED)""")
    }
}
