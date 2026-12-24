package com.budgetbuddy.frontend

/** An installed app that keeps its backups in memory. */
class FakeInstallation : Installation {
    private val list = mutableListOf<BackupInfo>()
    var restored: String? = null

    /** That of the backups, or null. */
    var password: String? = null

    /** As if the backups were from another computer. */
    var forgotten = false
    override val version = "1.0.0"
    override val startsWithComputer = false

    override suspend fun backups() = BackupList("folder", true, list.toList())

    override suspend fun backUp() {
        list += BackupInfo("copy.zip", "2026-12-23T10:00", BackupKind.MANUAL, password != null)
    }

    override val encryptsBackups get() = password != null

    override suspend fun encryptBackups(password: String?) {
        this.password = password
        backUp()
    }

    override suspend fun needsPassword(path: String) = forgotten

    override suspend fun restore(
        path: String,
        password: String?,
    ) {
        if (forgotten && password != this.password) throw WrongBackupPassword()
        restored = path
    }

    override suspend fun pickBackup(): String? = null

    override suspend fun chooseFolder() = false

    override suspend fun startWithComputer(on: Boolean) = Unit
}
