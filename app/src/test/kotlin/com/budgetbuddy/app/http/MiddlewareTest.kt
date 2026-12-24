package com.budgetbuddy.app.http

import java.time.Clock
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

import com.auth0.jwt.JWT
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

import com.budgetbuddy.api.ApiJson
import com.budgetbuddy.api.BudgetBuddyClient
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.ErrorDto
import com.budgetbuddy.api.HealthDto
import com.budgetbuddy.api.RegisterRequest
import com.budgetbuddy.app.AppConfig
import com.budgetbuddy.app.Backend
import com.budgetbuddy.platform.testing.TestDatabase

class MiddlewareTest {
    private val config = AppConfig(0, "test-secret-".repeat(4), listOf("http://localhost:8090"))
    private val database = TestDatabase.create()
    private val backend = Backend(config, database, Clock.systemUTC())

    @AfterEach
    fun closeDatabase() = database.close()

    private fun api(test: suspend ApplicationTestBuilder.() -> Unit) =
        testApplication {
            application {
                budgetBuddyApi(backend) {
                    get("/whoami") { call.respondText(call.userId.value) }
                    get("/missing") { throw notFound("Thing") }
                    get("/broken") { error("secret detail") }
                }
            }
            test()
        }

    private suspend fun ApplicationTestBuilder.session() =
        BudgetBuddyClient(client).register(RegisterRequest("ana@example.com", "correct horse", "Ana")).token

    private fun errorIn(body: String) = ApiJson.decodeFromString<ErrorDto>(body)

    @Test
    fun `health is public, also through the client`() =
        api {
            assertEquals(HttpStatusCode.OK, client.get("/health").status)
            assertEquals(HealthDto("ok"), BudgetBuddyClient(client).health())
        }

    @Test
    fun `private routes need a valid token`() =
        api {
            for (token in listOf(null, "nonsense")) {
                val response = client.get("/api/whoami") { token?.let { bearerAuth(it) } }
                assertEquals(HttpStatusCode.Unauthorized, response.status)
                assertEquals(ErrorCodes.UNAUTHORIZED, errorIn(response.bodyAsText()).code)
            }
        }

    @Test
    fun `without a database a session is not taken for an expired one`() =
        api {
            val token = session()
            database.close()
            val response = client.get("/api/whoami") { bearerAuth(token) }
            assertEquals(HttpStatusCode.InternalServerError, response.status)
            assertEquals(ErrorCodes.INTERNAL, errorIn(response.bodyAsText()).code)
        }

    @Test
    fun `the user comes from the token`() =
        api {
            val token = session()
            val subject = JWT.decode(token).subject
            assertEquals(subject, client.get("/api/whoami") { bearerAuth(token) }.bodyAsText())
        }

    @Test
    fun `errors have a code and hide internal details`() =
        api {
            val token = session()
            val missing = client.get("/api/missing") { bearerAuth(token) }
            assertEquals(HttpStatusCode.NotFound, missing.status)
            assertEquals(ErrorDto(ErrorCodes.NOT_FOUND, "Thing not found"), errorIn(missing.bodyAsText()))
            val broken = client.get("/api/broken") { bearerAuth(token) }
            assertEquals(HttpStatusCode.InternalServerError, broken.status)
            assertEquals(ErrorDto(ErrorCodes.INTERNAL, "Unexpected error"), errorIn(broken.bodyAsText()))
            assertEquals(ErrorCodes.NOT_FOUND, errorIn(client.get("/nowhere").bodyAsText()).code)
        }

    @Test
    fun `a request that is too large or is not JSON says so`() =
        api {
            suspend fun login(
                type: ContentType,
                body: String,
            ) = client.post("/api/auth/login") {
                contentType(type)
                setBody(body)
            }
            val large = login(ContentType.Application.Json, """{"email":"a@b.co","password":"${"x".repeat(70_000)}"}""")
            assertEquals(HttpStatusCode.PayloadTooLarge, large.status)
            assertEquals(ErrorCodes.TOO_LARGE, errorIn(large.bodyAsText()).code)
            val text = login(ContentType.Text.Plain, """{"email":"a@b.co","password":"x"}""")
            assertEquals(HttpStatusCode.UnsupportedMediaType, text.status)
            assertEquals(ErrorCodes.INVALID_REQUEST, errorIn(text.bodyAsText()).code)
        }

    @Test
    fun `only configured origins pass CORS`() =
        api {
            val allowed = client.get("/health") { header(HttpHeaders.Origin, "http://localhost:8090") }
            assertEquals("http://localhost:8090", allowed.headers[HttpHeaders.AccessControlAllowOrigin])
            val other = client.get("/health") { header(HttpHeaders.Origin, "http://evil.test") }
            assertEquals(HttpStatusCode.Forbidden, other.status)
        }

    @Test
    fun `the secret is required and never printed`() {
        assertFailsWith<IllegalStateException> { AppConfig.fromEnvironment(emptyMap()) }
        assertEquals(false, config.toString().contains(config.jwtSecret))
    }
}
