package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest

import com.budgetbuddy.api.SessionDto

@OptIn(ExperimentalTestApi::class)
class AppTest {
    @Test
    fun `shows the login without a session, in the chosen language`() =
        onComputer {
            val platform = FakePlatform()
            setContent { App(platform) }
            onNodeWithText("Inicia sesión").assertIsDisplayed()
            onNodeWithTag("language-en").performScrollTo().performClick()
            onNodeWithText("Password").assertExists()
            assertEquals("en", platform.storage["bb.language"])
        }

    @Test
    fun `the password is hidden until the user asks to see it`() =
        onComputer {
            setContent { App(FakePlatform()) }
            onNodeWithTag("email").assertIsFocused()
            onNodeWithTag("password").performTextInput("secreto")
            onNodeWithTag("password").assert(hasText("•••••••"))
            onNodeWithTag("password-show").performClick()
            onNodeWithTag("password").assert(hasText("secreto"))
            onNodeWithTag("password-show").performClick()
            onNodeWithTag("password").assert(hasText("•••••••"))
        }

    @Test
    fun `without connection the page says so and can try again`() =
        onComputer {
            // What Ktor throws in a browser.
            setContent { App(FakePlatform("bb.token" to "t") { throw Error("Fail to fetch") }) }
            waitForTag("retry")
        }

    @Test
    fun `navigates with the sidebar and with the address`() =
        onComputer {
            val platform = FakePlatform("bb.token" to "t")
            platform.location = "/accounts"
            setContent { App(platform) }
            onNodeWithTag("nav-accounts").assertIsSelected()
            onNodeWithTag("nav-budgets").performClick()
            onNodeWithTag("nav-budgets").assertIsSelected()
            assertEquals("/budgets", platform.location)
            runOnIdle { platform.goTo("/categories?type=income") }
            onNodeWithTag("nav-categories").assertIsSelected()
        }

    @Test
    fun `a session in use is renewed`() =
        onComputer {
            val server = FakeServer("/more", "POST /api/me/session" to { json(SessionDto("newer")) })
            setContent { App(server.platform) }
            waitUntil(timeoutMillis = PATIENCE) { server.platform.storage["bb.token"] == "newer" }
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/me").isNotEmpty() }
            click("nav-accounts")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/accounts").isNotEmpty() }
            assertEquals(1, server.sent("POST /api/me/session").size)
        }

    @Test
    fun `signing out forgets the token`() =
        onComputer {
            val platform = FakePlatform("bb.token" to "t")
            setContent { App(platform) }
            onNodeWithTag("logout").assertIsDisplayed().performClick()
            onNodeWithText("Inicia sesión").assertExists()
            assertNull(platform.storage["bb.token"])
        }
}
