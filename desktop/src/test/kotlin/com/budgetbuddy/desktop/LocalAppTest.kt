package com.budgetbuddy.desktop

import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.time.Clock
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime
import kotlinx.coroutines.runBlocking

import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir

import com.budgetbuddy.api.ApiException
import com.budgetbuddy.api.BudgetBuddyClient
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.LoginRequest
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.api.NewTokenRequest
import com.budgetbuddy.api.RegisterRequest
import com.budgetbuddy.frontend.BackupException
import com.budgetbuddy.frontend.BackupKind
import com.budgetbuddy.frontend.WrongBackupPassword

/** The whole app without its window, with the Postgres of the installer. */
@EnabledOnOs(OS.WINDOWS)
class LocalAppTest {
    // With what the folder of a user may have.
    @TempDir
    lateinit var temporary: File
    private val folder by lazy { DataFolder(File(temporary, "José Pérez")) }
    private var app: LocalApp? = null
    private var token: String? = null

    /** The processes of the databases that a test ended by force: they hold the logs until they notice. */
    private val ended = mutableListOf<ProcessHandle>()

    @AfterTest
    fun stop() {
        app?.stop()
        ended.forEach { it.onExit().get(30, TimeUnit.SECONDS) }
    }

    private fun create(version: String = "1.0.0"): LocalApp {
        app?.stop()
        val port = ServerSocket(0).use { it.localPort }
        return LocalApp(folder, version, port, Clock.systemDefaultZone()).also { app = it }
    }

    private fun client(app: LocalApp) =
        BudgetBuddyClient(
            DesktopPlatform(app, folder.settings, DesktopInstallation(app, "1.0.0")).http,
            token = { token },
        )

    private suspend fun BudgetBuddyClient.names() = accounts().map { it.name }

    private fun kinds(app: LocalApp) =
        app.backups
            .all()
            .map { it.kind }
            .toSet()

    @Test
    fun `keeps the data between starts, updates and restores`() =
        runBlocking {
            val first = create()
            first.start()
            var client = client(first)
            token = client.register(RegisterRequest("ana@example.com", "correct horse", "Ana")).token
            client.openAccount(NewAccountRequest("Nómina", "bank", 10_000))
            client.issueAccessToken(NewTokenRequest("Claude", "read"))
            first.backUp()
            client.revokeAccessTokens()
            val installation = DesktopInstallation(first, "1.0.0")
            val backup = installation.backups().backups.first { it.kind == BackupKind.MANUAL }
            client.openAccount(NewAccountRequest("Later", "bank", 0))

            // A file that is not a backup changes nothing.
            val other = File(temporary, "other.zip").apply { writeText("hello") }
            assertFailsWith<BackupException> { installation.restore(other.path) }
            assertEquals(setOf("Nómina", "Later"), client.names().toSet())

            val updated = create("1.1.0")
            updated.start()
            client = client(updated)
            // The session goes on, and there is a backup from before the update.
            assertEquals(setOf("Nómina", "Later"), client.names().toSet())
            assertTrue(BackupKind.BEFORE_UPDATE in kinds(updated))

            updated.restore(File(backup.path))
            assertEquals(listOf("Nómina"), client.names())
            // The one that was revoked after the backup does not come back.
            assertEquals(emptyList(), client.accessTokens())
            assertTrue(BackupKind.BEFORE_RESTORE in kinds(updated))
        }

    @Test
    fun `a broken database is put aside and the last backup comes back`() =
        runBlocking {
            val first = create()
            first.start()
            token = client(first).register(RegisterRequest("ana@example.com", "correct horse", "Ana")).token
            client(first).openAccount(NewAccountRequest("Nómina", "bank", 10_000))
            first.backUp()
            first.stop()
            assertTrue(File(folder.database, "global/pg_control").delete())

            val broken = create()
            assertFailsWith<IllegalStateException> { broken.start() }
            broken.recover()
            assertEquals(listOf("Nómina"), client(broken).names())
            assertTrue(
                folder.root
                    .list()
                    .orEmpty()
                    .any { it.startsWith("database-damaged-") },
            )
            token = null
            assertFailsWith<ApiException> { client(broken).login(LoginRequest("ana@example.com", "wrong password")) }
            client(broken).login(LoginRequest("ana@example.com", "correct horse"))
            Unit
        }

    @Test
    fun `backups with a password open here by themselves, and in another computer with it`() =
        runBlocking<Unit> {
            val first = create()
            first.start()
            token = client(first).register(RegisterRequest("ana@example.com", "correct horse", "Ana")).token
            client(first).openAccount(NewAccountRequest("Nómina", "bank", 10_000))
            val installation = DesktopInstallation(first, "1.0.0")
            installation.encryptBackups("battery staple")
            val backup = installation.backups().backups.first()
            assertTrue(backup.encrypted)
            assertFalse(installation.needsPassword(backup.path))
            assertFalse(folder.settings["backupKey"].orEmpty().contains("battery"))

            // Without a folder to keep them nothing changes.
            val good = first.backupFolder
            first.backupFolder = File(temporary, "file").apply { writeText("not a folder") }
            assertFailsWith<BackupException> { installation.encryptBackups(null) }
            assertTrue(installation.encryptsBackups)
            first.backupFolder = good

            // The database breaks: the last backup comes back without asking.
            first.stop()
            assertTrue(File(folder.database, "global/pg_control").delete())
            val broken = create()
            assertFailsWith<IllegalStateException> { broken.start() }
            broken.recover()
            assertEquals(listOf("Nómina"), client(broken).names())
            broken.stop()

            val file = File(temporary, "copy.bbcopy").also { File(backup.path).copyTo(it) }
            val other = DataFolder(File(temporary, "other"))
            val port = ServerSocket(0).use { it.localPort }
            val another = LocalApp(other, "1.0.0", port).also { app = it }
            another.start()
            val there = DesktopInstallation(another, "1.0.0")
            assertTrue(there.needsPassword(file.path))
            assertFailsWith<WrongBackupPassword> { there.restore(file.path, "battery stable") }
            assertTrue(there.backups().backups.isEmpty())
            there.restore(file.path, "battery staple")
            token = null
            val client = client(another)
            token = client.login(LoginRequest("ana@example.com", "correct horse")).token
            assertEquals(listOf("Nómina"), client.names())
        }

    @Test
    fun `a database that ends by itself starts again under the app`() =
        runBlocking {
            val app = create()
            app.start()
            val client = client(app)
            token = client.register(RegisterRequest("ana@example.com", "correct horse", "Ana")).token
            client.openAccount(NewAccountRequest("Nómina", "bank", 10_000))
            assertTrue(app.isWorking())
            endDatabase()
            assertFalse(app.isWorking())
            assertEquals(ErrorCodes.INTERNAL, assertFailsWith<ApiException> { client.accounts() }.code)
            // pg_ctl takes what is left of a start of two seconds ago for the new one.
            Thread.sleep(3_000)
            app.revive()
            assertEquals(listOf("Nómina"), client.names())

            // Once more at once: it is not a matter of starting it. And leaving does not wait for it.
            endDatabase()
            assertFailsWith<IllegalStateException> { app.revive() }
            val took = measureTime { app.leave() }
            assertTrue(took < 15.seconds, "It took $took")
        }

    private fun endDatabase() {
        val number = File(folder.database, "postmaster.pid").useLines { it.first().trim().toLong() }
        val process = ProcessHandle.of(number).get()
        ended += process.descendants().toList() + process
        process.destroyForcibly()
        process.onExit().get()
    }

    @Test
    fun `says that another program uses its port`() =
        runBlocking<Unit> {
            ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use {
                val blocked = LocalApp(folder, "1.0.0", it.localPort)
                assertEquals(it.localPort, assertFailsWith<PortTaken> { blocked.start() }.port)
            }
        }
}
