package com.budgetbuddy.desktop

import java.io.File
import java.net.BindException
import java.net.InetAddress
import java.net.ServerSocket
import java.security.SecureRandom
import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.HexFormat

import io.ktor.server.engine.EmbeddedServer
import org.slf4j.LoggerFactory

import com.budgetbuddy.app.AppConfig
import com.budgetbuddy.app.Backend
import com.budgetbuddy.app.budgetBuddyServer
import com.budgetbuddy.frontend.BackupKind
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.platform.job.DailyJob

/** Another program uses the port of the app. */
class PortTaken(
    val port: Int,
) : Exception("The port $port is taken")

/** Everything the app needs behind its window: the database, the backend and the backups. */
class LocalApp(
    private val folder: DataFolder,
    private val version: String,
    val port: Int = System.getenv("BUDGET_BUDDY_PORT")?.toInt() ?: PORT,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val settings = folder.settings
    private val postgres =
        LocalPostgres(
            LocalPostgres.installed(),
            folder.database,
            folder.logs,
            settings.getOrCreate("databasePassword", ::secret),
        )
    private var database: Database? = null
    private var backend: Backend? = null
    private var server: EmbeddedServer<*, *>? = null
    private var revivedAt = 0L

    var backupFolder: File
        get() = settings[BACKUP_FOLDER]?.let(::File) ?: folder.backups
        set(value) {
            settings[BACKUP_FOLDER] = value.path
        }

    private val backupKey get() = settings[BACKUP_KEY]?.let(BackupKey::ofText)

    val backups = BackupFiles({ backupFolder }, clock) { backupKey }

    val encryptsBackups: Boolean get() = settings[BACKUP_KEY] != null

    /**
     * The backups from now on need [password], or none if it is null. One is made at once: the last backup is always one
     * that this computer can open by itself.
     */
    suspend fun encryptBackups(password: String?) {
        val before = settings[BACKUP_KEY]
        settings[BACKUP_KEY] = password?.let { BackupKey.create(it).toText() }
        try {
            backUp()
        } catch (failure: Throwable) {
            settings[BACKUP_KEY] = before
            throw failure
        }
    }

    suspend fun start() {
        checkPort()
        try {
            val database =
                Database.connect(
                    postgres.start(),
                    LocalPostgres.USER,
                    settings["databasePassword"].orEmpty(),
                    maxConnections = 4,
                    waitMs = WAIT_MS,
                )
            this.database = database
            val before = settings[LAST_VERSION]
            if (before != null && before != version) backups.save(database, BackupKind.BEFORE_UPDATE)
            database.migrate()
            val backend =
                Backend(AppConfig(port, settings.getOrCreate("sessionSecret", ::secret)), database, clock)
            this.backend = backend
            backend.start()
            val daily = DailyJob("backup", clock) { backups.saveDaily(database) }
            server = budgetBuddyServer(backend, "127.0.0.1", listOf(daily)).also { it.start(wait = false) }
            settings[LAST_VERSION] = version
        } catch (failure: Throwable) {
            stop()
            throw failure
        }
    }

    suspend fun backUp() = backups.save(checkNotNull(database), BackupKind.MANUAL)

    suspend fun restore(
        file: File,
        password: String? = null,
    ) = backups.restore(file, checkNotNull(database), checkNotNull(backend), password)

    /** The last backup that does not need to ask for a password. */
    fun lastUsable(): File? = backups.all().map { File(it.path) }.firstOrNull { !backups.needsPassword(it) }

    /** Starts again with the last backup. The database that does not work stays in its folder, with another name. */
    suspend fun recover() {
        val last = checkNotNull(lastUsable()) { "There is no backup that can be opened" }
        stop()
        if (folder.database.exists()) {
            val moment = LocalDateTime.now(clock).format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
            val aside = File(folder.root, "database-damaged-$moment")
            check(folder.database.renameTo(aside)) { "${folder.database} cannot be renamed" }
        }
        // The new database is empty: there is nothing to keep before the update.
        settings[LAST_VERSION] = null
        start()
        restore(last)
    }

    /** False if the database ended without being asked to. */
    fun isWorking(): Boolean = postgres.isRunning()

    /** Starts the database again under the backend, that goes on. If it lasts so little, starting it is no solution. */
    @Synchronized
    fun revive() {
        if (database == null) return
        val now = clock.millis()
        check(now - revivedAt > REVIVE_AFTER_MS) { "The database ends again and again; see ${folder.logs}" }
        revivedAt = now
        postgres.start()
        LoggerFactory.getLogger("desktop").warn("The database had ended and was started again")
    }

    /** Stops because the user leaves. The first day there was nothing to back up when it started. */
    suspend fun leave() {
        try {
            if (postgres.isRunning()) database?.let { backups.saveDaily(it) }
        } catch (failure: Exception) {
            LoggerFactory.getLogger("desktop").error("There is no backup of today", failure)
        } finally {
            stop()
        }
    }

    @Synchronized
    fun stop() {
        server?.stop(GRACE_MS, STOP_MS)
        database?.close()
        if (File(folder.database, "postmaster.pid").exists()) postgres.stop()
        server = null
        database = null
        backend = null
        LoggerFactory.getLogger("desktop").info("Stopped")
    }

    private fun checkPort() {
        try {
            ServerSocket(port, 1, InetAddress.getByName("127.0.0.1")).close()
        } catch (_: BindException) {
            throw PortTaken(port)
        }
    }

    private companion object {
        /** Always the same, because the assistants have it in their settings. */
        const val PORT = 47600
        const val WAIT_MS = 5_000L
        const val REVIVE_AFTER_MS = 60_000L
        const val GRACE_MS = 200L
        const val STOP_MS = 2_000L
        const val LAST_VERSION = "lastVersion"
        const val BACKUP_FOLDER = "backupFolder"
        const val BACKUP_KEY = "backupKey"
        const val SECRET_BYTES = 32

        fun secret(): String = HexFormat.of().formatHex(ByteArray(SECRET_BYTES).also(SecureRandom()::nextBytes))
    }
}
