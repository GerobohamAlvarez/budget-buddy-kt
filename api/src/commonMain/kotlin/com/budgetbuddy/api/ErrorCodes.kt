package com.budgetbuddy.api

/** Stable codes of API errors. The frontend translates them; never rename one. */
object ErrorCodes {
    const val UNAUTHORIZED = "unauthorized"
    const val NOT_FOUND = "not_found"
    const val INVALID_REQUEST = "invalid_request"
    const val CONFLICT = "conflict"
    const val INTERNAL = "internal_error"
}
