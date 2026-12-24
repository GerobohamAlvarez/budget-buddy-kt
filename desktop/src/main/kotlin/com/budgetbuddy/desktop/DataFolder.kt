package com.budgetbuddy.desktop

import java.io.File
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.Properties

/** Where the user's data is. It is not inside the program, so updating or uninstalling does not touch it. */
class DataFolder(
    val root: File,
) {
    val database = File(root, "database")
    val logs = File(root, "logs")
    val backups = File(root, "backups")
    val settings by lazy { Settings(File(root, "settings.properties")) }

    private val showRequest = File(root, "show")
    private var lock: FileLock? = null

    /** False if the app is already open with these data. */
    fun claim(): Boolean {
        root.mkdirs()
        val channel =
            FileChannel.open(File(root, "lock").toPath(), StandardOpenOption.CREATE, StandardOpenOption.WRITE)
        lock = channel.tryLock()
        if (lock == null) channel.close() else showRequest.delete()
        return lock != null
    }

    /** Asks the app that is already open to show its window. */
    fun askToShow() {
        showRequest.createNewFile()
    }

    /** True once for each time somebody asked. */
    fun wasAskedToShow(): Boolean = showRequest.delete()

    companion object {
        fun ofUser(): DataFolder =
            DataFolder(
                System.getenv("BUDGET_BUDDY_DATA")?.let(::File)
                    ?: File(System.getenv("LOCALAPPDATA") ?: System.getProperty("user.home"), "BudgetBuddyData"),
            )
    }
}

/** Small values kept in [file], also what the web app keeps in the browser. */
class Settings(
    private val file: File,
) {
    private val values = Properties()

    init {
        if (file.exists()) file.reader().use(values::load)
    }

    @Synchronized
    operator fun get(key: String): String? = values.getProperty(key)

    @Synchronized
    operator fun set(
        key: String,
        value: String?,
    ) {
        if (value == null) values.remove(key) else values[key] = value
        // The computer may be switched off at any moment: there is always a whole file.
        file.absoluteFile.parentFile.mkdirs()
        val written = File(file.path + ".new")
        written.writer().use { values.store(it, null) }
        Files.move(
            written.toPath(),
            file.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
            StandardCopyOption.ATOMIC_MOVE,
        )
    }

    /** The value of [key], created the first time. */
    @Synchronized
    fun getOrCreate(
        key: String,
        create: () -> String,
    ): String = get(key) ?: create().also { set(key, it) }
}
