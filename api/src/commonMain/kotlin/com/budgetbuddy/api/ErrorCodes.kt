package com.budgetbuddy.api

/** Stable codes of API errors. The frontend translates them; never rename one. */
object ErrorCodes {
    const val UNAUTHORIZED = "unauthorized"
    const val NOT_FOUND = "not_found"
    const val INVALID_REQUEST = "invalid_request"
    const val CONFLICT = "conflict"
    const val INTERNAL = "internal_error"

    const val INVALID_CREDENTIALS = "invalid_credentials"
    const val EMAIL_ALREADY_REGISTERED = "email_already_registered"
    const val INVALID_EMAIL = "invalid_email"
    const val WEAK_PASSWORD = "weak_password"
    const val INVALID_NAME = "invalid_name"
    const val BASE_CURRENCY_LOCKED = "base_currency_locked"
}
