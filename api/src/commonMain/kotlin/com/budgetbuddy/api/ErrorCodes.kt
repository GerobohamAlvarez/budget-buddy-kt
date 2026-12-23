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

    const val INVALID_AMOUNT = "invalid_amount"
    const val INVALID_COLOR = "invalid_color"
    const val INVALID_DESCRIPTION = "invalid_description"
    const val CATEGORY_NAME_TAKEN = "category_name_taken"
    const val ACCOUNT_NOT_FOUND = "account_not_found"
    const val CATEGORY_NOT_FOUND = "category_not_found"
}
