package com.budgetbuddy.app.http

import io.ktor.http.HttpStatusCode

import com.budgetbuddy.api.ErrorCodes

/** Ends the request with [status] and an error body with [code]. Thrown only by the HTTP layer. */
class ApiError(
    val status: HttpStatusCode,
    val code: String,
    message: String,
) : RuntimeException(message)

fun notFound(what: String): ApiError = ApiError(HttpStatusCode.NotFound, ErrorCodes.NOT_FOUND, "$what not found")

fun invalidRequest(message: String): ApiError = ApiError(HttpStatusCode.BadRequest, ErrorCodes.INVALID_REQUEST, message)

fun conflict(
    message: String,
    code: String = ErrorCodes.CONFLICT,
): ApiError = ApiError(HttpStatusCode.Conflict, code, message)

fun unprocessable(
    code: String,
    message: String,
): ApiError = ApiError(HttpStatusCode.UnprocessableEntity, code, message)
