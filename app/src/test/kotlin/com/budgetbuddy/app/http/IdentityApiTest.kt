package com.budgetbuddy.app.http

import kotlin.test.assertEquals

import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import org.junit.jupiter.api.Test

import com.budgetbuddy.api.BudgetBuddyClient
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.LoginRequest
import com.budgetbuddy.api.PreferencesDto
import com.budgetbuddy.api.ProfileDto
import com.budgetbuddy.api.RegisterRequest
import com.budgetbuddy.api.UpdateProfileRequest
import com.budgetbuddy.app.ApiTest
import com.budgetbuddy.sharedkernel.domain.UserId

class IdentityApiTest : ApiTest() {
    private val english = PreferencesDto("en", "USD", "yyyy-MM-dd", "sunday", "dark")

    @Test
    fun `registers, signs in and reads the profile`() =
        api {
            anonymous().register(RegisterRequest("Ana@Example.com", PASSWORD, "Ana", english))
            val session = anonymous().login(LoginRequest("ana@example.com", PASSWORD))
            val ana = BudgetBuddyClient(client, token = { session.token })
            assertEquals(ProfileDto("ana@example.com", "Ana", english, false), ana.profile())
        }

    @Test
    fun `rejects bad registrations with their code`() =
        api {
            signedIn("ana")
            val cases =
                listOf(
                    Triple(RegisterRequest("ana@example.com", PASSWORD, "A"), 409, ErrorCodes.EMAIL_ALREADY_REGISTERED),
                    Triple(RegisterRequest("eva", PASSWORD, "A"), 422, ErrorCodes.INVALID_EMAIL),
                    Triple(RegisterRequest("eva@example.com", "short", "A"), 422, ErrorCodes.WEAK_PASSWORD),
                    Triple(RegisterRequest("eva@example.com", PASSWORD, " "), 422, ErrorCodes.INVALID_NAME),
                    Triple(
                        RegisterRequest("eva@example.com", PASSWORD, "A", PreferencesDto(language = "fr")),
                        400,
                        ErrorCodes.INVALID_REQUEST,
                    ),
                )
            for ((request, status, code) in cases) {
                assertError(HttpStatusCode.fromValue(status), code) { anonymous().register(request) }
            }
            val malformed =
                client.post("/api/auth/register") {
                    contentType(ContentType.Application.Json)
                    setBody("{")
                }
            assertEquals(HttpStatusCode.BadRequest, malformed.status)
        }

    @Test
    fun `a wrong password and an unknown email look the same`() =
        api {
            signedIn("ana")
            for (request in listOf(LoginRequest("ana@example.com", "x"), LoginRequest("eva@example.com", PASSWORD))) {
                assertError(HttpStatusCode.Unauthorized, ErrorCodes.INVALID_CREDENTIALS) { anonymous().login(request) }
            }
        }

    @Test
    fun `too many wrong passwords make that email wait, also with the right one`() =
        api {
            signedIn("ana")
            signedIn("eva")
            repeat(LoginThrottle.FREE_ATTEMPTS) {
                assertError(HttpStatusCode.Unauthorized, ErrorCodes.INVALID_CREDENTIALS) {
                    anonymous().login(LoginRequest("ana@example.com", "wrong"))
                }
            }
            assertError(HttpStatusCode.TooManyRequests, ErrorCodes.TOO_MANY_ATTEMPTS) {
                anonymous().login(LoginRequest("ana@example.com", PASSWORD))
            }
            anonymous().login(LoginRequest("eva@example.com", PASSWORD))
        }

    @Test
    fun `each user changes only their own profile`() =
        api {
            val ana = signedIn("ana")
            val eva = signedIn("eva")
            ana.updateProfile(UpdateProfileRequest("Ana B"))
            ana.changePreferences(english)
            assertEquals(ProfileDto("ana@example.com", "Ana B", english, false), ana.profile())
            assertEquals(ProfileDto("eva@example.com", "eva", PreferencesDto(), false), eva.profile())
            assertError(HttpStatusCode.UnprocessableEntity, ErrorCodes.INVALID_NAME) {
                ana.updateProfile(UpdateProfileRequest(""))
            }
            assertError(HttpStatusCode.BadRequest, ErrorCodes.INVALID_REQUEST) {
                ana.changePreferences(PreferencesDto(theme = "pink"))
            }
        }

    @Test
    fun `a renewed session is still of the same user`() =
        api {
            val renewed = signedIn("ana").renewSession()
            assertEquals("ana", BudgetBuddyClient(client, token = { renewed.token }).profile().name)
        }

    @Test
    fun `needs a session of an existing user`() =
        api {
            assertPrivate("GET /me", "POST /me/session", "PUT /me/profile", "PUT /me/preferences")
            val ghost = BudgetBuddyClient(client, token = { backend.tokens.issue(UserId("ghost"), "v1") })
            assertError(HttpStatusCode.Unauthorized, ErrorCodes.UNAUTHORIZED) { ghost.profile() }
        }
}
