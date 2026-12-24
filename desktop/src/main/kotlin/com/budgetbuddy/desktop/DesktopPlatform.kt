package com.budgetbuddy.desktop

import java.awt.FileDialog
import java.awt.Frame
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Base64
import javax.swing.JFileChooser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.defaultRequest
import org.slf4j.LoggerFactory

import com.budgetbuddy.frontend.BackupException
import com.budgetbuddy.frontend.BackupList
import com.budgetbuddy.frontend.ClientPlatform
import com.budgetbuddy.frontend.Installation
import com.budgetbuddy.frontend.PickedFile
import com.budgetbuddy.frontend.WrongBackupPassword

/** [ClientPlatform] of the app for Windows: the backend of this computer, and its files and clock. */
class DesktopPlatform(
    private val app: LocalApp,
    private val settings: Settings,
    override val installation: Installation,
) : ClientPlatform {
    override val http =
        HttpClient(CIO) {
            install(HttpTimeout) { requestTimeoutMillis = REQUEST_MS }
            defaultRequest { url("http://127.0.0.1:${app.port}") }
        }

    override var location: String = ""

    override val mcpUrl = "http://127.0.0.1:${app.port}/mcp"

    /** There is no address to change by hand. */
    override fun onLocationChange(listener: (String) -> Unit) = Unit

    private var onNew: () -> Unit = {}

    override fun onNewTransaction(listener: () -> Unit) {
        onNew = listener
    }

    fun newTransaction() = onNew()

    override fun read(key: String): String? = settings[key]

    override fun write(
        key: String,
        value: String?,
    ) {
        settings[key] = value
    }

    override suspend fun pickFile(): PickedFile? =
        withContext(Dispatchers.IO) {
            chooseFile("*.csv;*.txt")?.let { PickedFile(it.name, Base64.getEncoder().encodeToString(it.readBytes())) }
        }

    override fun saveFile(
        name: String,
        text: String,
    ) {
        val dialog = FileDialog(null as Frame?, null, FileDialog.SAVE)
        dialog.file = name
        dialog.isVisible = true
        // With a byte order mark, so spreadsheets know it is UTF-8.
        dialog.files.firstOrNull()?.writeText(if (text.startsWith(MARK)) text else MARK + text)
    }

    override fun copy(text: String) =
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)

    override fun today(): String = LocalDate.now().toString()

    override fun localTime(instant: String): String =
        Instant
            .parse(instant)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
            .truncatedTo(ChronoUnit.MINUTES)
            .toString()

    private companion object {
        const val REQUEST_MS = 60_000L
        const val MARK = "\uFEFF"
    }
}

/** [Installation] of [app]. What fails is written in the log and told to the user in their words. */
class DesktopInstallation(
    private val app: LocalApp,
    override val version: String,
) : Installation {
    override suspend fun backups(): BackupList =
        attempt { BackupList(app.backupFolder.path, app.backupFolder.isDirectory, app.backups.all()) }

    override suspend fun backUp() = attempt { app.backUp() }

    override val encryptsBackups: Boolean get() = app.encryptsBackups

    override suspend fun encryptBackups(password: String?) = attempt { app.encryptBackups(password) }

    override suspend fun needsPassword(path: String) = attempt { app.backups.needsPassword(File(path)) }

    override suspend fun restore(
        path: String,
        password: String?,
    ) = attempt { app.restore(File(path), password) }

    override suspend fun pickBackup(): String? = attempt { chooseFile("*.zip;*.bbcopy", app.backupFolder)?.path }

    override suspend fun chooseFolder(): Boolean =
        attempt {
            val chooser = JFileChooser(app.backupFolder)
            chooser.fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            val chosen = chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION
            if (chosen) app.backupFolder = chooser.selectedFile
            chosen
        }

    override val startsWithComputer: Boolean?
        get() = if (StartWithWindows.isPossible) StartWithWindows.isOn else null

    override suspend fun startWithComputer(on: Boolean) = attempt { StartWithWindows.change(on) }

    private suspend fun <T> attempt(action: suspend () -> T): T =
        try {
            withContext(Dispatchers.IO) { action() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: BackupLocked) {
            throw WrongBackupPassword()
        } catch (failure: Exception) {
            LoggerFactory.getLogger("desktop").error("It did not work", failure)
            throw BackupException(failure)
        }
}

/** Asks for a file with a name like [pattern]; null if the user gives up. */
private fun chooseFile(
    pattern: String,
    folder: File? = null,
): File? {
    val dialog = FileDialog(null as Frame?, null, FileDialog.LOAD)
    dialog.file = pattern
    folder?.let { dialog.directory = it.path }
    dialog.isVisible = true
    return dialog.files.firstOrNull()
}
