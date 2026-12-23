package com.budgetbuddy.frontend.i18n

import com.budgetbuddy.api.ApiException
import com.budgetbuddy.api.ErrorCodes

/** What to tell the user about a failed call to the API. */
fun Texts.error(failure: Exception): String = if (failure is ApiException) error(failure.code) else errorNetwork

fun Texts.error(code: String): String =
    when (code) {
        ErrorCodes.INVALID_CREDENTIALS -> errorInvalidCredentials
        ErrorCodes.EMAIL_ALREADY_REGISTERED -> errorEmailTaken
        ErrorCodes.INVALID_EMAIL -> errorInvalidEmail
        ErrorCodes.WEAK_PASSWORD -> errorWeakPassword
        ErrorCodes.INVALID_NAME -> errorInvalidName
        ErrorCodes.BASE_CURRENCY_LOCKED -> errorCurrencyLocked
        ErrorCodes.INVALID_AMOUNT -> errorAmount
        ErrorCodes.INVALID_COLOR -> errorColor
        ErrorCodes.INVALID_DESCRIPTION -> errorDescription
        ErrorCodes.CATEGORY_NAME_TAKEN -> errorCategoryName
        ErrorCodes.ACCOUNT_NOT_FOUND -> errorAccountMissing
        ErrorCodes.CATEGORY_NOT_FOUND -> errorCategoryMissing
        ErrorCodes.CONFLICT -> errorConflict
        ErrorCodes.NOT_FOUND -> errorNotFound
        ErrorCodes.INVALID_REQUEST -> errorInvalidRequest
        ErrorCodes.UNAUTHORIZED -> sessionExpired
        else -> errorUnexpected
    }
