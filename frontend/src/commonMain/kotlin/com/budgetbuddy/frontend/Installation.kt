package com.budgetbuddy.frontend

/** What only the app installed in the computer can do; the web app has none of it. */
interface Installation {
    val version: String

    suspend fun backups(): BackupList

    suspend fun backUp()

    val encryptsBackups: Boolean

    /** From now on a backup opens in another computer only with [password]; with null, without any. */
    suspend fun encryptBackups(password: String?)

    /** Whether the user has to write the password of the backup in [path] to restore it. */
    suspend fun needsPassword(path: String): Boolean

    /** Replaces all the data of the app, of every user, with those of the backup in [path]. */
    suspend fun restore(
        path: String,
        password: String? = null,
    )

    /** Lets the user choose the file of a backup; null if they give up. */
    suspend fun pickBackup(): String?

    /** Lets the user choose where the backups go; false if they give up. */
    suspend fun chooseFolder(): Boolean

    /** Null if it cannot be chosen. */
    val startsWithComputer: Boolean?

    suspend fun startWithComputer(on: Boolean)
}

/** [reachable] is false if [folder] is, for example, in a disk that is not connected. */
class BackupList(
    val folder: String,
    val reachable: Boolean,
    val backups: List<BackupInfo>,
)

/** [takenAt] is in the time of the user, as `2026-12-23T09:41`. */
class BackupInfo(
    val path: String,
    val takenAt: String,
    val kind: BackupKind,
    val encrypted: Boolean = false,
)

enum class BackupKind(
    val fileName: String,
) {
    DAILY("daily"),
    MANUAL("manual"),
    BEFORE_UPDATE("before-update"),
    BEFORE_RESTORE("before-restore"),
}

/** Something of the [Installation] did not work, and nothing changed. */
open class BackupException(
    cause: Throwable? = null,
) : Exception(cause)

/** The password is not that of the backup, or the file is damaged: nobody can tell which. */
class WrongBackupPassword : BackupException()
