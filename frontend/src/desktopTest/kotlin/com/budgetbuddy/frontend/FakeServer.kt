package com.budgetbuddy.frontend

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runSkikoComposeUiTest
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import io.ktor.http.headersOf

import com.budgetbuddy.api.AboutUserDto
import com.budgetbuddy.api.ApiJson
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.ErrorDto
import com.budgetbuddy.api.FinancialOverviewResponse
import com.budgetbuddy.api.PortfolioDto
import com.budgetbuddy.api.PreferencesDto
import com.budgetbuddy.api.ProfileDto

/** What the server got: `GET /api/accounts`, its query and its body. */
class Request(
    val route: String,
    val query: String,
    val body: String,
)

/**
 * Server for screen tests. [routes] answers `METHOD /api/path` with JSON; what is not there answers 404.
 * The user is already signed in.
 */
class FakeServer(
    location: String,
    vararg routes: Pair<String, () -> String>,
) {
    val answers =
        mutableMapOf(
            "GET /api/me" to { json(ProfileDto("ana@example.com", "Ana", PreferencesDto(), false)) },
            "GET /api/me/about" to { json(AboutUserDto()) },
            "GET /api/me/proposals" to { "[]" },
            "GET /api/funds" to { json(PortfolioDto(emptyList())) },
            "GET /api/reports/overview" to { json(FinancialOverviewResponse(null)) },
            *routes,
        )

    /** `METHOD /api/path` that fail, with their code. */
    val failures = mutableMapOf<String, String>()
    val requests = mutableListOf<Request>()
    val platform = FakePlatform("bb.token" to "t") { answer(it) }.also { it.location = location }

    fun sent(route: String): List<Request> = requests.filter { it.route == route }

    private suspend fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        val route = "${request.method.value} ${request.url.encodedPath}"
        requests += Request(route, request.url.encodedQuery, request.body.toByteArray().decodeToString())
        failures[route]?.let { return respond(json(ErrorDto(it, "")), HttpStatusCode.UnprocessableEntity, JSON) }
        val answer = answers[route]
        return when {
            answer != null -> respond(answer(), HttpStatusCode.OK, JSON)
            else -> respond(json(ErrorDto(ErrorCodes.NOT_FOUND, "")), HttpStatusCode.NotFound, JSON)
        }
    }

    companion object {
        private val JSON = headersOf(HttpHeaders.ContentType, "application/json")
    }
}

inline fun <reified T> json(value: T): String = ApiJson.encodeToString(value)

/** How long a test waits for something: more than the usual second, as the computer can be building the rest. */
const val PATIENCE = 5_000L

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitForTag(tag: String) =
    waitUntil(timeoutMillis = PATIENCE) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.waitForText(text: String) =
    waitUntil(timeoutMillis = PATIENCE) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

/** Waits for the element and clicks it. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.click(tag: String) {
    waitForTag(tag)
    onNodeWithTag(tag).performClick()
}

/** Chooses the option [value] of the select [tag]. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.choose(
    tag: String,
    value: String,
) {
    click(tag)
    click("$tag-$value")
}

/** The app in a window with room for the menu at the side. */
@OptIn(ExperimentalTestApi::class)
fun onComputer(test: suspend ComposeUiTest.() -> Unit) = runSkikoComposeUiTest(Size(1280f, 900f), block = test)
