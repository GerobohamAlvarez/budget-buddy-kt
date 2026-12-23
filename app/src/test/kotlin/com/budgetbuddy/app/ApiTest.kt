package com.budgetbuddy.app

import java.time.Clock
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

import io.ktor.client.request.request
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import org.junit.jupiter.api.AfterEach

import com.budgetbuddy.api.ApiException
import com.budgetbuddy.api.ApiJson
import com.budgetbuddy.api.BudgetBuddyClient
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.ErrorDto
import com.budgetbuddy.api.RegisterRequest
import com.budgetbuddy.app.http.budgetBuddyApi
import com.budgetbuddy.platform.testing.TestDatabase

/** Base of the API tests: the whole backend, used through the client the frontend uses. */
abstract class ApiTest {
    protected val database = TestDatabase.create()
    protected val backend =
        Backend(AppConfig(0, "test-secret-".repeat(4), bcryptCost = 4), database, Clock.systemUTC())

    @AfterEach
    fun closeDatabase() = database.close()

    protected fun api(test: suspend ApplicationTestBuilder.() -> Unit) =
        testApplication {
            application { budgetBuddyApi(backend) }
            test()
        }

    protected fun ApplicationTestBuilder.anonymous() = BudgetBuddyClient(client)

    /** A client signed in as a new user called [name]. */
    protected suspend fun ApplicationTestBuilder.signedIn(name: String): BudgetBuddyClient {
        val session = anonymous().register(RegisterRequest("$name@example.com", PASSWORD, name))
        return BudgetBuddyClient(client, token = { session.token })
    }

    protected suspend fun assertError(
        status: HttpStatusCode,
        code: String,
        call: suspend () -> Unit,
    ) {
        val error = assertFailsWith<ApiException> { call() }
        assertEquals(status.value to code, error.status to error.code)
    }

    /** Each `METHOD /path` answers 401 without a session. */
    protected suspend fun ApplicationTestBuilder.assertPrivate(vararg endpoints: String) {
        for (endpoint in endpoints) {
            val (method, path) = endpoint.split(' ')
            val response = client.request("/api$path") { this.method = HttpMethod.parse(method) }
            assertEquals(HttpStatusCode.Unauthorized, response.status, endpoint)
            assertEquals(ErrorCodes.UNAUTHORIZED, ApiJson.decodeFromString<ErrorDto>(response.bodyAsText()).code)
        }
    }

    protected companion object {
        const val PASSWORD = "correct horse"
    }
}
