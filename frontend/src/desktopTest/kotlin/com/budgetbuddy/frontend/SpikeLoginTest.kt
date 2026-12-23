package com.budgetbuddy.frontend

import kotlin.test.Test

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest

@OptIn(ExperimentalTestApi::class)
class SpikeLoginTest {
    @Test
    fun `greets the user`() =
        runComposeUiTest {
            setContent { SpikeLogin() }
            onNodeWithTag("email").performTextInput("ana@example.com")
            onNodeWithText("Entrar").performClick()
            onNodeWithTag("greeting").assertTextEquals("Hola, ana@example.com!")
        }
}
