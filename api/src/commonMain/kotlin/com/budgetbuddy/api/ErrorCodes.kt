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
    const val ACCOUNT_ARCHIVED = "account_archived"
    const val ACCOUNT_BALANCE_NOT_ZERO = "account_balance_not_zero"
    const val ACCOUNT_IN_USE = "account_in_use"
    const val CATEGORY_IN_USE = "category_in_use"
    const val INVALID_REPLACEMENT = "invalid_replacement"
    const val NOT_PENDING = "not_pending"
    const val SAME_ACCOUNT = "same_account"
    const val INVALID_PERIOD = "invalid_period"
    const val RECURRENCE_STOPPED = "recurrence_stopped"
    const val INVALID_RULE_TEXT = "invalid_rule_text"
    const val RULE_TEXT_TAKEN = "rule_text_taken"
    const val NOT_AN_EXPENSE = "not_an_expense"
    const val WRONG_PASSWORD = "wrong_password"
    const val UNREADABLE_FILE = "unreadable_file"
    const val TOO_MANY_ROWS = "too_many_rows"
}
