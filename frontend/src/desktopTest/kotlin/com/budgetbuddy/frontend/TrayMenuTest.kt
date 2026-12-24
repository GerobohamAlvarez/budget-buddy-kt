package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest

import com.budgetbuddy.frontend.i18n.SpanishTexts
import com.budgetbuddy.frontend.theme.ThemeMode
import com.budgetbuddy.frontend.ui.Tone

@OptIn(ExperimentalTestApi::class)
class TrayMenuTest {
    private val done = mutableListOf<String>()
    private val actions =
        TrayActions({ done += "open" }, { done += "add" }, { done += "backUp" }, { done += "quit" })

    @Test
    fun `each option does its own`() =
        runComposeUiTest {
            val status = TrayStatus(SpanishTexts.trayWorks("hoy 13:38"), Tone.GOOD, works = true)
            setContent { TrayMenu(SpanishTexts, ThemeMode.DARK, status, actions) }
            onNodeWithTag("tray-status").assertTextEquals("Funcionando · última copia hoy 13:38")
            listOf("open", "add", "back-up", "quit").forEach { onNodeWithTag("tray-$it").performClick() }
            assertEquals(listOf("open", "add", "backUp", "quit"), done)
        }

    @Test
    fun `without the data it can only be opened or closed`() =
        runComposeUiTest {
            val status = TrayStatus(SpanishTexts.trayDown, Tone.BAD, works = false)
            setContent { TrayMenu(SpanishTexts, ThemeMode.LIGHT, status, actions) }
            onNodeWithTag("tray-add").assertIsNotEnabled()
            onNodeWithTag("tray-back-up").assertIsNotEnabled()
            onNodeWithTag("tray-quit").performClick()
            assertEquals(listOf("quit"), done)
        }
}
