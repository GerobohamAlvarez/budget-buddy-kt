package com.budgetbuddy.app.http

import java.util.UUID
import kotlinx.coroutines.CancellationException

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.auth.principal
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.ContentTransformationException
import io.ktor.server.plugins.PayloadTooLargeException
import io.ktor.server.plugins.bodylimit.RequestBodyLimit
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.util.AttributeKey
import org.slf4j.LoggerFactory
import org.slf4j.event.Level

import com.budgetbuddy.api.ApiJson
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.ErrorDto
import com.budgetbuddy.api.HealthDto
import com.budgetbuddy.app.Backend
import com.budgetbuddy.app.mcp.budgetBuddyMcp
import com.budgetbuddy.identity.application.query.GetCredentialsVersionQuery
import com.budgetbuddy.platform.security.JwtTokens
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.infrastructure.ConcurrencyConflict

const val SESSION_AUTH = "session"

/** The whole HTTP API: middleware, public routes and, behind the session token, everything else. */
fun Application.budgetBuddyApi(
    backend: Backend,
    privateRoutes: Route.() -> Unit = {},
) {
    install(ContentNegotiation) { json(ApiJson) }
    install(RequestBodyLimit) {
        bodyLimit { if (it.request.path().startsWith("/api/auth/")) MAX_PUBLIC_BODY else MAX_BODY }
    }
    installErrors()
    installLogging()
    installSessions(backend)
    if (backend.config.allowedOrigins.isNotEmpty()) {
        install(CORS) {
            backend.config.allowedOrigins.forEach { origin ->
                allowHost(origin.substringAfter("://"), schemes = listOf(origin.substringBefore("://")))
            }
            allowHeader(HttpHeaders.Authorization)
            allowHeader(HttpHeaders.ContentType)
            allowMethod(HttpMethod.Put)
            allowMethod(HttpMethod.Patch)
            allowMethod(HttpMethod.Delete)
        }
    }
    budgetBuddyMcp(backend)
    routing {
        get("/health") { call.respond(HealthDto("ok")) }
        route("/api") {
            get("/health") { call.respond(HealthDto("ok")) }
            get("/openapi.json") { call.respond(openApi) }
            authRoutes(backend)
            authenticate(SESSION_AUTH) {
                profileRoutes(backend)
                accountRoutes(backend)
                categoryRoutes(backend)
                transactionRoutes(backend)
                splitRoutes(backend)
                fundRoutes(backend)
                priceRoutes(backend)
                accessRoutes(backend)
                adviceRoutes(backend)
                accountArchiveRoutes(backend)
                categoryDeletionRoutes(backend)
                occurrenceRoutes(backend)
                transferRoutes(backend)
                conversionRoutes(backend)
                recurrenceRoutes(backend)
                budgetRoutes(backend)
                savingsGoalRoutes(backend)
                reportRoutes(backend)
                ruleRoutes(backend)
                importRoutes(backend)
                exportRoutes(backend)
                privateRoutes()
            }
        }
    }
}

/** The user of the session token. The only source of identity: never read it from the request. */
val ApplicationCall.userId: UserId
    get() = userIdOrNull ?: error("Route without authentication")

private val ApplicationCall.userIdOrNull: UserId?
    get() = principal<JWTPrincipal>()?.subject?.let { UserId(it) }

private fun Application.installSessions(backend: Backend) {
    install(Authentication) {
        jwt(SESSION_AUTH) {
            verifier(backend.tokens.verifier)
            validate { credential ->
                val user = credential.subject?.takeIf { it.isNotBlank() } ?: return@validate null
                val current =
                    try {
                        backend.queryBus.ask(GetCredentialsVersionQuery(UserId(user)))
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (failure: Exception) {
                        // Ktor would take it for a token that is not valid, and the user would lose the session.
                        attributes.put(SESSION_FAILURE, failure)
                        return@validate null
                    }
                val signedWith = credential.payload.getClaim(JwtTokens.CREDENTIALS_CLAIM).asString()
                if (current != null && current == signedWith) JWTPrincipal(credential.payload) else null
            }
            challenge { _, _ ->
                call.attributes.getOrNull(SESSION_FAILURE)?.let { throw it }
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ErrorDto(ErrorCodes.UNAUTHORIZED, "A valid session token is required"),
                )
            }
        }
    }
}

private fun Application.installErrors() {
    val log = LoggerFactory.getLogger("http")
    install(StatusPages) {
        exception<ApiError> { call, error ->
            call.respond(error.status, ErrorDto(error.code, error.message.orEmpty()))
        }
        exception<BadRequestException> { call, _ ->
            call.respond(HttpStatusCode.BadRequest, ErrorDto(ErrorCodes.INVALID_REQUEST, "The request is not valid"))
        }
        exception<PayloadTooLargeException> { call, _ ->
            call.respond(HttpStatusCode.PayloadTooLarge, ErrorDto(ErrorCodes.TOO_LARGE, "The request is too large"))
        }
        exception<ContentTransformationException> { call, _ ->
            call.respond(
                HttpStatusCode.UnsupportedMediaType,
                ErrorDto(ErrorCodes.INVALID_REQUEST, "The request must be JSON"),
            )
        }
        exception<ConcurrencyConflict> { call, _ ->
            call.respond(
                HttpStatusCode.Conflict,
                ErrorDto(ErrorCodes.CONFLICT, "The data changed meanwhile; try again"),
            )
        }
        exception<Throwable> { call, error ->
            log.error(
                "${call.request.httpMethod.value} ${call.request.path()} failed, user=${call.userIdOrNull}",
                error,
            )
            call.respond(HttpStatusCode.InternalServerError, ErrorDto(ErrorCodes.INTERNAL, "Unexpected error"))
        }
        status(HttpStatusCode.NotFound) { call, status ->
            call.respond(status, ErrorDto(ErrorCodes.NOT_FOUND, "Resource not found"))
        }
    }
}

private fun Application.installLogging() {
    install(CallLogging) {
        level = Level.INFO
        filter { !it.request.path().endsWith("/health") }
        mdc("requestId") { UUID.randomUUID().toString().take(REQUEST_ID_LENGTH) }
        format { call ->
            "${call.response.status()?.value} ${call.request.httpMethod.value} ${call.request.path()} " +
                "user=${call.userIdOrNull ?: "-"}"
        }
    }
}

private val SESSION_FAILURE = AttributeKey<Exception>("session-failure")
private const val REQUEST_ID_LENGTH = 8

/** Anyone can send those of sign in; the rest may have a file. The same as nginx.conf. */
private const val MAX_PUBLIC_BODY = 64L * 1024
private const val MAX_BODY = 10L * 1024 * 1024
