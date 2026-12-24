package com.budgetbuddy.desktop

import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Point
import java.awt.TrayIcon
import java.time.LocalDate
import javax.imageio.ImageIO
import kotlin.concurrent.thread
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPainter
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.slf4j.LoggerFactory

import com.budgetbuddy.frontend.App
import com.budgetbuddy.frontend.BackupException
import com.budgetbuddy.frontend.StartScreen
import com.budgetbuddy.frontend.TrayActions
import com.budgetbuddy.frontend.TrayMenu
import com.budgetbuddy.frontend.TrayStatus
import com.budgetbuddy.frontend.i18n.Formats
import com.budgetbuddy.frontend.i18n.Language
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.theme.ThemeMode
import com.budgetbuddy.frontend.ui.Tone

/** Opens the app without its window, only next to the clock. */
const val HIDDEN = "--hidden"

private const val TITLE = "Budget Buddy"
private const val TRAY_TOLD = "trayTold"
private const val SHOW_CHECK_MS = 400L
private const val REPLACED_CHECK_MS = 500L
private const val DATABASE_CHECK_MS = 2_000L
private const val LEAVE_MS = 30_000L
private const val WIDTH = 1280
private const val HEIGHT = 840

private sealed interface Phase {
    data object Starting : Phase

    class Running(
        val platform: DesktopPlatform,
    ) : Phase

    class Failed(
        val failure: Exception,
    ) : Phase
}

fun main(args: Array<String>) {
    val folder = DataFolder.ofUser()
    System.setProperty("budgetbuddy.logs", folder.logs.path)
    System.setProperty("logback.configurationFile", "logback-desktop.xml")
    if (!folder.claim()) return folder.askToShow()
    val version = System.getProperty("budgetbuddy.version") ?: "dev"
    val program = ProgramWatch.ofInstalled()
    val app = LocalApp(folder, version)
    // Also when Windows shuts down without asking.
    Runtime.getRuntime().addShutdownHook(Thread(app::stop))
    run(app, folder, program, version, visibleAtStart = HIDDEN !in args)
}

private fun run(
    app: LocalApp,
    folder: DataFolder,
    program: ProgramWatch,
    version: String,
    visibleAtStart: Boolean,
) = application {
    val settings = folder.settings
    val screen = remember { GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds }
    val icon = remember { ImageIO.read(DataFolder::class.java.getResource("/icon.png")).toPainter() }
    val texts = Language.of(settings["bb.language"]).texts
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf<Point?>(null) }
    var down by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(visibleAtStart) }
    var shown by remember { mutableStateOf(0) }
    var phase by remember { mutableStateOf<Phase>(Phase.Starting) }

    fun show() {
        visible = true
        shown++
    }

    fun begin(start: suspend () -> Unit) {
        phase = Phase.Starting
        scope.launch {
            phase =
                try {
                    withContext(Dispatchers.IO) { start() }
                    Phase.Running(DesktopPlatform(app, settings, DesktopInstallation(app, version)))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    LoggerFactory.getLogger("desktop").error("The app does not start", failure)
                    show()
                    Phase.Failed(failure)
                }
        }
    }

    fun quit() {
        if (leaving) return
        leaving = true
        visible = false
        endWithoutWaiting()
        scope.launch {
            withContext(Dispatchers.IO) { app.leave() }
            exitApplication()
        }
    }

    val clock = clockIcon(icon, TITLE, onOpen = ::show, onMenu = { menu = it })

    fun tell(text: String) = clock.displayMessage(TITLE, text, TrayIcon.MessageType.NONE)

    fun backUp() {
        val installation = (phase as? Phase.Running)?.platform?.installation ?: return
        scope.launch {
            tell(
                try {
                    installation.backUp()
                    texts.backedUp
                } catch (_: BackupException) {
                    texts.errorBackup
                },
            )
        }
    }

    LaunchedEffect(Unit) { begin(app::start) }
    LaunchedEffect(Unit) {
        while (!program.wasReplaced()) delay(REPLACED_CHECK_MS)
        LoggerFactory.getLogger("desktop").info("Another version is being installed")
        leaving = true
        visible = false
        endWithoutWaiting()
        // The new version makes a backup before it changes anything.
        withContext(Dispatchers.IO) { app.stop() }
        exitApplication()
    }
    LaunchedEffect(Unit) {
        while (true) {
            if (folder.wasAskedToShow()) show()
            delay(SHOW_CHECK_MS)
        }
    }
    LaunchedEffect(phase) {
        while (phase is Phase.Running) {
            delay(DATABASE_CHECK_MS)
            // Twice: a new version may be taking its place, and then the app closes.
            if (withContext(Dispatchers.IO) { app.isWorking() }) continue
            delay(REPLACED_CHECK_MS * 2)
            if (leaving || program.wasReplaced() || withContext(Dispatchers.IO) { app.isWorking() }) continue
            down = true
            tell(texts.trayDownNote)
            try {
                withContext(Dispatchers.IO) { app.revive() }
                tell(texts.trayBack)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                LoggerFactory.getLogger("desktop").error("The database does not start again", failure)
                withContext(Dispatchers.IO) { app.stop() }
                show()
                phase = Phase.Failed(failure)
            } finally {
                down = false
            }
        }
    }
    menu?.let { place ->
        ClockMenuWindow(place, TITLE, onClose = { menu = null }) {
            fun closing(action: () -> Unit): () -> Unit =
                {
                    menu = null
                    action()
                }
            TrayMenu(
                texts,
                ThemeMode.of(settings["bb.theme"]),
                remember(phase, down) { status(texts, phase, down, app) },
                TrayActions(
                    open = closing(::show),
                    add =
                        closing {
                            show()
                            (phase as? Phase.Running)?.platform?.newTransaction()
                        },
                    backUp = closing(::backUp),
                    quit = closing(::quit),
                ),
            )
        }
    }
    Window(
        onCloseRequest = {
            visible = false
            if (settings[TRAY_TOLD] == null) {
                tell(texts.trayStillOpen)
                settings[TRAY_TOLD] = "yes"
            }
        },
        state =
            rememberWindowState(
                // A window as big as the screen of a laptop has no room to spare around it.
                if (screen.height > HEIGHT) WindowPlacement.Floating else WindowPlacement.Maximized,
                position = WindowPosition.PlatformDefault,
                size = DpSize(minOf(WIDTH, screen.width).dp, minOf(HEIGHT, screen.height).dp),
            ),
        visible = visible,
        title = TITLE,
        icon = icon,
    ) {
        LaunchedEffect(Unit) { window.minimumSize = Dimension(400, 560) }
        LaunchedEffect(shown) {
            if (shown > 0) {
                window.isMinimized = false
                window.toFront()
            }
        }
        val theme = ThemeMode.of(settings["bb.theme"])
        when (val current = phase) {
            is Phase.Running -> {
                App(current.platform)
            }

            is Phase.Starting -> {
                StartScreen(texts, theme)
            }

            is Phase.Failed -> {
                val taken = (current.failure as? PortTaken)?.port
                StartScreen(
                    texts,
                    theme,
                    problem = taken?.let(texts::portTaken) ?: texts.startFailed(folder.logs.path),
                    onRetry = { begin(app::start) },
                    onRecover =
                        { begin(app::recover) }
                            .takeIf { taken == null && app.backups.all().isNotEmpty() },
                )
            }
        }
    }
}

/** Leaving waits for the backup and the database, but not for ever. What is left of the database is ended next time. */
private fun endWithoutWaiting() {
    thread(isDaemon = true, name = "leave") {
        Thread.sleep(LEAVE_MS)
        LoggerFactory.getLogger("desktop").error("The app does not end by itself")
        Runtime.getRuntime().halt(1)
    }
}

private fun status(
    texts: Texts,
    phase: Phase,
    down: Boolean,
    app: LocalApp,
): TrayStatus {
    if (down || phase is Phase.Failed) return TrayStatus(texts.trayDown, Tone.BAD, works = false)
    if (phase !is Phase.Running) return TrayStatus(texts.starting, Tone.WARNING, works = false)
    val last =
        app.backups.all().firstOrNull()?.let {
            val (day, hour) = it.takenAt.split('T')
            if (day ==
                LocalDate.now().toString()
            ) {
                texts.today(hour)
            } else {
                "${Formats(datePattern = "dd/MM").date(day)} $hour"
            }
        }
    return TrayStatus(texts.trayWorks(last), Tone.GOOD, works = true)
}
