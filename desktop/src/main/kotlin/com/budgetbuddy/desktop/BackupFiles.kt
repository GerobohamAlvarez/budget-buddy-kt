package com.budgetbuddy.desktop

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

/** The backups in [folder], one file each, with their moment and kind in the name. */
class BackupFiles(
    private val folder: () -> File,
    private val clock: Clock,
) {
    /** The newest first. Files with another name are not ours. */
    fun all(): List<BackupInfo> =
        folder()
            .listFiles()
            .orEmpty()
            .mapNotNull { file ->
                val (moment, kind) = NAME.matchEntire(file.name)?.destructured ?: return@mapNotNull null
                val known = BackupKind.entries.firstOrNull { it.fileName == kind } ?: return@mapNotNull null
                BackupInfo(file.path, LocalDateTime.parse(moment, MOMENT).toString().take(MINUTES), known)
            }.sortedByDescending { File(it.path).name }

    suspend fun save(
        database: Database,
        kind: BackupKind,
    ) {
        val folder = folder()
        check(folder.isDirectory || folder.mkdirs()) { "$folder is not there" }
        val name = "budget-buddy-${LocalDateTime.now(clock).format(MOMENT)}-${kind.fileName}.zip"
        val unfinished = File(folder, "$name.new")
        try {
            unfinished.outputStream().use {
                DatabaseBackup(database).write(it)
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

    /** All of it or nothing. What there was is kept in another backup. No token works after it. */
    suspend fun restore(
        file: File,
        database: Database,
        backend: Backend,
    ) {
        if (!DatabaseBackup(database).isEmpty()) save(database, BackupKind.BEFORE_RESTORE)
        database.transaction {
            file.inputStream().buffered().use { DatabaseBackup(database).restore(it) }
            backend.start()
            backend.revokeAccessTokens()
        }
        backend.generateDueOccurrences()
    }

    private companion object {
        const val DAYS_KEPT = 30
        const val MINUTES = 16
        val MOMENT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")
        val NAME = Regex("""budget-buddy-(\d{4}-\d{2}-\d{2}-\d{6})-([a-z-]+)\.zip""")
    }
}
