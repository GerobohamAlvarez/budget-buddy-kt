package com.budgetbuddy.desktop

import java.awt.MouseInfo
import java.awt.Point
import java.awt.Rectangle
import java.awt.SystemTray
import java.awt.Toolkit
import java.awt.TrayIcon
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState

private const val MENU_WIDTH = 288
private const val MENU_HEIGHT = 230

/** The icon next to the clock, with [onMenu] instead of the menu of Windows, that cannot look like the app. */
@Composable
fun clockIcon(
    icon: Painter,
    title: String,
    onOpen: () -> Unit,
    onMenu: (Point) -> Unit,
): TrayIcon {
    val open by rememberUpdatedState(onOpen)
    val menu by rememberUpdatedState(onMenu)
    val density = LocalDensity.current
    val trayIcon = remember { TrayIcon(icon.toAwtImage(density, LayoutDirection.Ltr, Size(16f, 16f)), title) }
    DisposableEffect(Unit) {
        trayIcon.addMouseListener(
            object : MouseAdapter() {
                override fun mouseReleased(event: MouseEvent) {
                    when (event.button) {
                        MouseEvent.BUTTON1 -> open()
                        MouseEvent.BUTTON3 -> menu(menuPlace())
                    }
                }
            },
        )
        // With the keyboard.
        trayIcon.addActionListener { open() }
        if (SystemTray.isSupported()) SystemTray.getSystemTray().add(trayIcon)
        onDispose { if (SystemTray.isSupported()) SystemTray.getSystemTray().remove(trayIcon) }
    }
    return trayIcon
}

/** A small window with the menu in [place]. It goes away when the user does something else. */
@Composable
fun ClockMenuWindow(
    place: Point,
    title: String,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    val close by rememberUpdatedState(onClose)
    Window(
        onCloseRequest = onClose,
        state =
            remember(place) {
                WindowState(
                    position = WindowPosition(place.x.dp, place.y.dp),
                    width = MENU_WIDTH.dp,
                    height = MENU_HEIGHT.dp,
                )
            },
        title = title,
        undecorated = true,
        transparent = true,
        resizable = false,
        alwaysOnTop = true,
        onPreviewKeyEvent = { event -> (event.key == Key.Escape).also { if (it) onClose() } },
    ) {
        DisposableEffect(Unit) {
            val listener =
                object : WindowFocusListener {
                    override fun windowGainedFocus(event: WindowEvent) = Unit

                    override fun windowLostFocus(event: WindowEvent) = close()
                }
            window.addWindowFocusListener(listener)
            window.toFront()
            window.requestFocus()
            onDispose { window.removeWindowFocusListener(listener) }
        }
        content()
    }
}

/** Where the pointer is now, in the part of its screen that the taskbar leaves free. */
private fun menuPlace(): Point {
    val pointer = MouseInfo.getPointerInfo()
    val screen = pointer.device.defaultConfiguration
    val taken = Toolkit.getDefaultToolkit().getScreenInsets(screen)
    val whole = screen.bounds
    val free =
        Rectangle(
            whole.x + taken.left,
            whole.y + taken.top,
            whole.width - taken.left - taken.right,
            whole.height - taken.top - taken.bottom,
        )
    return menuPlace(pointer.location, free)
}

/** The corner of the menu: up and to the left of [pointer], and always whole inside [free]. */
internal fun menuPlace(
    pointer: Point,
    free: Rectangle,
): Point {
    val margin = 8
    return Point(
        (pointer.x - MENU_WIDTH).coerceIn(free.x + margin, free.x + free.width - MENU_WIDTH - margin),
        (pointer.y - MENU_HEIGHT).coerceIn(free.y + margin, free.y + free.height - MENU_HEIGHT - margin),
    )
}
