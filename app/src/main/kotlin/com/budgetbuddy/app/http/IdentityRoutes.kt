package com.budgetbuddy.app.http

import java.time.DayOfWeek

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put

import com.budgetbuddy.api.AccessTokenDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.IssuedTokenDto
import com.budgetbuddy.api.LoginRequest
import com.budgetbuddy.api.McpCallDto
import com.budgetbuddy.api.NewTokenRequest
import com.budgetbuddy.api.PasswordRequest
import com.budgetbuddy.api.PreferencesDto
import com.budgetbuddy.api.ProfileDto
import com.budgetbuddy.api.RegisterRequest
import com.budgetbuddy.api.SessionDto
import com.budgetbuddy.api.UpdateProfileRequest
import com.budgetbuddy.app.Backend
import com.budgetbuddy.identity.application.command.ChangePasswordCommand
import com.budgetbuddy.identity.application.command.ChangePreferencesCommand
import com.budgetbuddy.identity.application.command.IssueAccessTokenCommand
import com.budgetbuddy.identity.application.command.RegisterUserCommand
import com.budgetbuddy.identity.application.command.RevokeAccessTokenCommand
import com.budgetbuddy.identity.application.command.RevokeAllAccessTokensCommand
import com.budgetbuddy.identity.application.command.UpdateProfileCommand
import com.budgetbuddy.identity.application.query.GetCredentialsVersionQuery
import com.budgetbuddy.identity.application.query.GetProfileQuery
import com.budgetbuddy.identity.application.query.ListAccessTokensQuery
import com.budgetbuddy.identity.application.query.VerifyCredentialsQuery
import com.budgetbuddy.identity.domain.aggregate.AccessTokenError
import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.events.AccessScope
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.identity.events.DateFormat
import com.budgetbuddy.identity.events.Language
import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.identity.events.Theme
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.platform.security.PersonalTokens
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse

/** Public routes: registration and login. */
fun Route.authRoutes(backend: Backend) {
    post("/auth/register") {
        val request = call.receive<RegisterRequest>()
        val userId = UserId()
        backend.commandBus
            .dispatch(
                RegisterUserCommand(
                    userId,
                    request.email,
                    request.password,
                    request.name,
                    request.preferences.toDomain(),
                ),
            ).getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, SessionDto(backend.newSession(userId)))
    }
    val throttle = LoginThrottle(backend.clock)
    post("/auth/login") {
        val request = call.receive<LoginRequest>()
        throttle.attempt(request.email)?.let { wait ->
            call.response.header(HttpHeaders.RetryAfter, wait.toSeconds() + 1)
            throw ApiError(HttpStatusCode.TooManyRequests, ErrorCodes.TOO_MANY_ATTEMPTS, "Too many attempts; wait")
        }
        val userId =
            backend.queryBus.ask(VerifyCredentialsQuery(request.email, request.password))
                ?: throw ApiError(
                    HttpStatusCode.Unauthorized,
                    ErrorCodes.INVALID_CREDENTIALS,
                    "Wrong email or password",
                )
        throttle.succeeded(request.email)
        call.respond(SessionDto(backend.newSession(userId)))
    }
}

fun Route.profileRoutes(backend: Backend) {
    get("/me") {
        val profile =
            backend.queryBus.ask(GetProfileQuery(call.userId))
                ?: throw ApiError(HttpStatusCode.Unauthorized, ErrorCodes.UNAUTHORIZED, "The user no longer exists")
        call.respond(
            ProfileDto(profile.email, profile.name, profile.preferences.toDto(), profile.baseCurrencyLocked),
        )
    }
    put("/me/profile") {
        val request = call.receive<UpdateProfileRequest>()
        backend.commandBus
            .dispatch(UpdateProfileCommand(call.userId, request.name))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    put("/me/preferences") {
        val preferences = call.receive<PreferencesDto>().toDomain()
        backend.commandBus
            .dispatch(ChangePreferencesCommand(call.userId, preferences))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

fun Route.accessRoutes(backend: Backend) {
    // The app calls it while the user works, so the session ends only when nobody uses it.
    post("/me/session") {
        val current = checkNotNull(call.principal<JWTPrincipal>()).payload
        val renewed =
            backend.tokens.renew(current)
                ?: throw ApiError(HttpStatusCode.Unauthorized, ErrorCodes.UNAUTHORIZED, "Sign in again")
        call.respond(SessionDto(renewed))
    }
    put("/me/password") {
        val request = call.receive<PasswordRequest>()
        backend.commandBus
            .dispatch(ChangePasswordCommand(call.userId, request.currentPassword, request.newPassword))
            .getOrElse { throw it.toApiError() }
        call.respond(SessionDto(backend.newSession(call.userId)))
    }
    get("/me/tokens") {
        call.respond(
            backend.queryBus.ask(ListAccessTokensQuery(call.userId)).map {
                AccessTokenDto(
                    it.tokenId.value,
                    it.name,
                    it.scope.apiName,
                    it.issuedOn.toString(),
                    it.expiresOn.toString(),
                )
            },
        )
    }
    post("/me/tokens") {
        val request = call.receive<NewTokenRequest>()
        val id = AccessTokenId()
        val token = PersonalTokens.create()
        val scope = parseEnum<AccessScope>("scope", request.scope)
        backend.commandBus
            .dispatch(
                IssueAccessTokenCommand(id, call.userId, request.name, scope, TokenHash(PersonalTokens.hash(token))),
            ).getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, IssuedTokenDto(id.value, token))
    }
    delete("/me/tokens") {
        backend.commandBus.dispatch(RevokeAllAccessTokensCommand(call.userId)).getOrElse { throw it.toApiError() }
        backend.mcpProposals.removeAll(call.userId)
        call.respond(HttpStatusCode.NoContent)
    }
    delete("/me/tokens/{id}") {
        backend.commandBus
            .dispatch(RevokeAccessTokenCommand(AccessTokenId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        backend.mcpProposals.removeOf(call.userId, call.id)
        call.respond(HttpStatusCode.NoContent)
    }
    get("/me/mcp-calls") {
        call.respond(
            backend.mcpCalls.last(call.userId).map {
                McpCallDto(it.tokenName, it.tool, it.calledAt.toString(), it.errorCode)
            },
        )
    }
}

private suspend fun Backend.newSession(userId: UserId): String =
    tokens.issue(userId, checkNotNull(queryBus.ask(GetCredentialsVersionQuery(userId))) { "The user has no password" })

private fun AccessTokenError.toApiError(): ApiError =
    when (this) {
        AccessTokenError.NotFound -> notFound("Token")
        AccessTokenError.AlreadyExists -> conflict("The token already exists")
        AccessTokenError.InvalidName -> unprocessable(ErrorCodes.INVALID_NAME, "The name needs 1 to 80 characters")
    }

internal fun UserError.toApiError(): ApiError =
    when (this) {
        UserError.NotFound -> {
            notFound("User")
        }

        UserError.AlreadyExists -> {
            ApiError(HttpStatusCode.Conflict, ErrorCodes.CONFLICT, "The user already exists")
        }

        UserError.EmailAlreadyRegistered -> {
            ApiError(HttpStatusCode.Conflict, ErrorCodes.EMAIL_ALREADY_REGISTERED, "The email is already registered")
        }

        UserError.InvalidEmail -> {
            ApiError(HttpStatusCode.UnprocessableEntity, ErrorCodes.INVALID_EMAIL, "The email is not valid")
        }

        UserError.WrongPassword -> {
            unprocessable(ErrorCodes.WRONG_PASSWORD, "The current password is not correct")
        }

        UserError.WeakPassword -> {
            ApiError(
                HttpStatusCode.UnprocessableEntity,
                ErrorCodes.WEAK_PASSWORD,
                "The password needs at least 10 characters and cannot be the email",
            )
        }

        UserError.InvalidName -> {
            ApiError(HttpStatusCode.UnprocessableEntity, ErrorCodes.INVALID_NAME, "The name needs 1 to 80 characters")
        }

        UserError.InvalidAbout -> {
            unprocessable(ErrorCodes.INVALID_ABOUT, "A number is out of range, or the note has over 500 characters")
        }

        UserError.BaseCurrencyLocked -> {
            ApiError(
                HttpStatusCode.Conflict,
                ErrorCodes.BASE_CURRENCY_LOCKED,
                "The base currency cannot change once there are transactions",
            )
        }
    }

private val languages = mapOf("es" to Language.SPANISH, "en" to Language.ENGLISH)
private val currencies = Currency.entries.associateBy { it.name }
private val dateFormats =
    mapOf(
        "dd/MM/yyyy" to DateFormat.DAY_MONTH_YEAR,
        "MM/dd/yyyy" to DateFormat.MONTH_DAY_YEAR,
        "yyyy-MM-dd" to DateFormat.YEAR_MONTH_DAY,
    )
private val weekStarts =
    mapOf("monday" to DayOfWeek.MONDAY, "saturday" to DayOfWeek.SATURDAY, "sunday" to DayOfWeek.SUNDAY)
private val themes = mapOf("system" to Theme.SYSTEM, "light" to Theme.LIGHT, "dark" to Theme.DARK)

private fun PreferencesDto.toDomain(): Preferences =
    Preferences(
        language = languages.valueFor("language", language),
        baseCurrency = currencies.valueFor("baseCurrency", baseCurrency),
        dateFormat = dateFormats.valueFor("dateFormat", dateFormat),
        firstDayOfWeek = weekStarts.valueFor("firstDayOfWeek", firstDayOfWeek),
        theme = themes.valueFor("theme", theme),
    )

private fun Preferences.toDto(): PreferencesDto =
    PreferencesDto(
        language = languages.keyFor(language),
        baseCurrency = currencies.keyFor(baseCurrency),
        dateFormat = dateFormats.keyFor(dateFormat),
        firstDayOfWeek = weekStarts.keyFor(firstDayOfWeek),
        theme = themes.keyFor(theme),
    )

private fun <T> Map<String, T>.valueFor(
    field: String,
    key: String,
): T = this[key] ?: throw invalidRequest("$field must be one of ${keys.joinToString()}")

private fun <T> Map<String, T>.keyFor(value: T): String = entries.first { it.value == value }.key
