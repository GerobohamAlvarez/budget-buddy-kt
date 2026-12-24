package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import io.ktor.http.headersOf

import com.budgetbuddy.api.ApiJson
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.ErrorDto
import com.budgetbuddy.api.PreferencesDto
import com.budgetbuddy.api.ProfileDto

@OptIn(ExperimentalTestApi::class)
class IdentityScreensTest {
    private var profile = ProfileDto("ana@example.com", "Ana", PreferencesDto(), false)
    private val requests = mutableListOf<String>()

    private fun MockRequestHandleScope.json(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    private fun MockRequestHandleScope.failure(
        status: HttpStatusCode,
        code: String,
    ) = json(ApiJson.encodeToString(ErrorDto(code, "")), status)

    private suspend fun MockRequestHandleScope.server(request: HttpRequestData): HttpResponseData {
        val body = request.body.toByteArray().decodeToString()
        requests += "${request.method.value} ${request.url.encodedPath}"
        return when (request.url.encodedPath) {
            "/api/auth/login" -> {
                if ("correct" in body) {
                    json("""{"token":"t"}""")
                } else {
                    failure(HttpStatusCode.Unauthorized, ErrorCodes.INVALID_CREDENTIALS)
                }
            }

            "/api/auth/register" -> {
                failure(HttpStatusCode.Conflict, ErrorCodes.EMAIL_ALREADY_REGISTERED)
            }

            "/api/me" -> {
                if (request.headers[HttpHeaders.Authorization] == "Bearer t") {
                    json(ApiJson.encodeToString(profile))
                } else {
                    failure(HttpStatusCode.Unauthorized, ErrorCodes.UNAUTHORIZED)
                }
            }

            else -> {
                json("", HttpStatusCode.NoContent)
            }
        }
    }

    private fun platform(vararg stored: Pair<String, String>) = FakePlatform(*stored) { server(it) }

    private fun ComposeUiTest.waitForTag(tag: String) = waitUntil(timeoutMillis = PATIENCE) { nodes(tag) > 0 }

    private fun ComposeUiTest.nodes(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size

    private fun ComposeUiTest.waitForText(text: String) =
        waitUntil(timeoutMillis = PATIENCE) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun `signs in after a wrong password`() =
        onComputer {
            val platform = platform()
            setContent { App(platform) }
            onNodeWithTag("submit").performScrollTo().performClick()
            onNodeWithTag("email-error").assertTextEquals("Este campo es obligatorio.")
            onNodeWithTag("email").performTextInput("ana@example.com")
            onNodeWithTag("password").performTextInput("wrong")
            onNodeWithTag("submit").performScrollTo().performClick()
            waitForText("Email o contraseña incorrectos.")
            onNodeWithTag("password").performTextReplacement("correct")
            onNodeWithTag("submit").performScrollTo().performClick()
            waitForTag("nav-dashboard")
            assertEquals("t", platform.storage["bb.token"])
        }

    @Test
    fun `registration checks the form and shows a repeated email next to it`() =
        onComputer {
            setContent { App(platform()) }
            onNodeWithTag("switch-form").performClick()
            onNodeWithTag("name").performTextInput("Ana")
            onNodeWithTag("email").performTextInput("ana@example.com")
            onNodeWithTag("password").performTextInput("short")
            onNodeWithTag("submit").performScrollTo().performClick()
            waitForTag("password-error")
            assertEquals(emptyList(), requests)
            onNodeWithTag("password").performTextInput(" but longer")
            onNodeWithTag("submit").performScrollTo().performClick()
            waitForText("Ya hay una cuenta con ese email.")
        }

    @Test
    fun `an expired session goes back to the login`() =
        onComputer {
            val platform = platform("bb.token" to "old")
            setContent { App(platform) }
            waitForText("Tu sesión ha caducado. Vuelve a entrar.")
            assertNull(platform.storage["bb.token"])
        }

    @Test
    fun `preferences apply at once and are saved`() =
        onComputer {
            val platform = platform("bb.token" to "t")
            platform.location = "/profile"
            setContent { App(platform) }
            waitForTag("pref-language")
            onNodeWithTag("pref-language").performClick()
            onNodeWithTag("pref-language-en").performClick()
            waitForText("Profile and preferences")
            onNodeWithTag("pref-theme").performClick()
            onNodeWithTag("pref-theme-dark").performClick()
            waitUntil(timeoutMillis = PATIENCE) {
                platform.storage["bb.theme"] == "dark" &&
                    requests.count { "preferences" in it } == 2
            }
            onNodeWithTag("profile-name").performTextReplacement("Ana B")
            onNodeWithTag("profile-save").performClick()
            waitForTag("profile-saved")
        }
}
