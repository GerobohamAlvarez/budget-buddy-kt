package com.budgetbuddy.app.http

import java.math.BigDecimal
import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth

import io.ktor.server.application.ApplicationCall

import com.budgetbuddy.app.Backend
import com.budgetbuddy.identity.application.query.GetProfileQuery
import com.budgetbuddy.sharedkernel.domain.Currency

// Reading of requests: a value that is not valid ends them with 400 `invalid_request`.

private val YEARS = 1900..2200

fun parseDate(text: String): LocalDate =
    try {
        LocalDate.parse(text).also { if (it.year !in YEARS) throw invalidRequest("The year is out of range") }
    } catch (_: DateTimeException) {
        throw invalidRequest("Dates are yyyy-MM-dd")
    }

fun parseMonth(text: String): YearMonth =
    try {
        YearMonth.parse(text).also { if (it.year !in YEARS) throw invalidRequest("The year is out of range") }
    } catch (_: DateTimeException) {
        throw invalidRequest("Months are yyyy-MM")
    }

/** A number with a decimal point, like `13.0548`. */
fun parseDecimal(
    field: String,
    text: String,
): BigDecimal =
    text.takeIf { Regex("""\d{1,15}(\.\d{1,20})?""").matches(it) }?.let(::BigDecimal)
        ?: throw invalidRequest("$field must be a number like 13.0548")

/** The query parameter, or null if it is missing or empty. */
fun ApplicationCall.query(name: String): String? = request.queryParameters[name]?.takeIf { it.isNotEmpty() }

fun ApplicationCall.queryInt(name: String): Int? =
    query(name)?.let { it.toIntOrNull() ?: throw invalidRequest("$name must be a number") }

/** The value called [name] in the API: enum constants in lower case. */
inline fun <reified T : Enum<T>> parseEnum(
    field: String,
    name: String,
): T =
    enumValues<T>().firstOrNull { it.apiName == name }
        ?: throw invalidRequest("$field must be one of ${enumValues<T>().joinToString { it.apiName }}")

val Enum<*>.apiName: String get() = name.lowercase()

/** Currency of every account and transaction of the user of the session. */
suspend fun ApplicationCall.baseCurrency(backend: Backend): Currency =
    checkNotNull(backend.queryBus.ask(GetProfileQuery(userId))) { "The user has no profile" }.preferences.baseCurrency
