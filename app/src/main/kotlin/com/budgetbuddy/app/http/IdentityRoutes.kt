package com.budgetbuddy.app.http

import java.time.DayOfWeek

import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put

import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.LoginRequest
import com.budgetbuddy.api.PreferencesDto
import com.budgetbuddy.api.ProfileDto
import com.budgetbuddy.api.RegisterRequest
import com.budgetbuddy.api.SessionDto
import com.budgetbuddy.api.UpdateProfileRequest
import com.budgetbuddy.app.Backend
import com.budgetbuddy.identity.application.command.ChangePreferencesCommand
import com.budgetbuddy.identity.application.command.RegisterUserCommand
import com.budgetbuddy.identity.application.command.UpdateProfileCommand
import com.budgetbuddy.identity.application.query.GetProfileQuery
import com.budgetbuddy.identity.application.query.VerifyCredentialsQuery
import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.events.DateFormat
import com.budgetbuddy.identity.events.Language
import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.identity.events.Theme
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
        call.respond(HttpStatusCode.Created, SessionDto(backend.tokens.issue(userId)))
    }
    post("/auth/login") {
        val request = call.receive<LoginRequest>()
        val userId =
            backend.queryBus.ask(VerifyCredentialsQuery(request.email, request.password))
                ?: throw ApiError(
                    HttpStatusCode.Unauthorized,
                    ErrorCodes.INVALID_CREDENTIALS,
                    "Wrong email or password",
                )
        call.respond(SessionDto(backend.tokens.issue(userId)))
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

private fun UserError.toApiError(): ApiError =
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
