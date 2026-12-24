package com.budgetbuddy.frontend.i18n

import com.budgetbuddy.api.ApiException
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.frontend.BackupException
import com.budgetbuddy.frontend.WrongBackupPassword

/** What to tell the user about a failed call to the API. */
fun Texts.error(failure: Exception): String =
    when (failure) {
        is ApiException -> error(failure.code)
        is WrongBackupPassword -> errorBackupPassword
        is BackupException -> errorBackup
        else -> errorNetwork
    }

fun Texts.error(code: String): String =
    when (code) {
        ErrorCodes.INVALID_CREDENTIALS -> errorInvalidCredentials
        ErrorCodes.EMAIL_ALREADY_REGISTERED -> errorEmailTaken
        ErrorCodes.INVALID_EMAIL -> errorInvalidEmail
        ErrorCodes.WEAK_PASSWORD -> errorWeakPassword
        ErrorCodes.INVALID_NAME -> errorInvalidName
        ErrorCodes.INVALID_ABOUT -> errorAbout
        ErrorCodes.TOO_MANY_PROPOSALS -> errorTooManyProposals
        ErrorCodes.BASE_CURRENCY_LOCKED -> errorCurrencyLocked
        ErrorCodes.INVALID_AMOUNT -> errorAmount
        ErrorCodes.INVALID_COLOR -> errorColor
        ErrorCodes.INVALID_DESCRIPTION -> errorDescription
        ErrorCodes.CATEGORY_NAME_TAKEN -> errorCategoryName
        ErrorCodes.ACCOUNT_NOT_FOUND -> errorAccountMissing
        ErrorCodes.CATEGORY_NOT_FOUND -> errorCategoryMissing
        ErrorCodes.ACCOUNT_ARCHIVED -> errorAccountArchived
        ErrorCodes.ACCOUNT_BALANCE_NOT_ZERO -> errorAccountBalance
        ErrorCodes.ACCOUNT_IN_USE -> errorAccountInUse
        ErrorCodes.CATEGORY_IN_USE -> errorCategoryInUse
        ErrorCodes.INVALID_REPLACEMENT -> errorReplacement
        ErrorCodes.PAST_DATE -> errorPastDate
        ErrorCodes.INVALID_SPLIT -> errorInvalidSplit
        ErrorCodes.WRONG_KIND -> errorWrongKind
        ErrorCodes.NOT_PENDING -> errorNotPending
        ErrorCodes.STILL_PENDING -> errorStillPending
        ErrorCodes.SAME_ACCOUNT -> errorSameAccount
        ErrorCodes.INVALID_PERIOD -> errorPeriod
        ErrorCodes.RECURRENCE_STOPPED -> errorRecurrenceStopped
        ErrorCodes.INVALID_RULE_TEXT -> errorRuleText
        ErrorCodes.RULE_TEXT_TAKEN -> errorRuleTaken
        ErrorCodes.NOT_AN_EXPENSE -> errorNotAnExpense
        ErrorCodes.WRONG_PASSWORD -> errorWrongPassword
        ErrorCodes.UNREADABLE_FILE -> errorUnreadableFile
        ErrorCodes.TOO_LARGE -> errorTooLarge
        ErrorCodes.TOO_MANY_ATTEMPTS -> errorTooManyAttempts
        ErrorCodes.TOO_MANY_ROWS -> errorTooManyRows
        ErrorCodes.ALREADY_IMPORTED -> errorAlreadyImported
        ErrorCodes.INVALID_ISIN -> errorIsin
        ErrorCodes.ISIN_TAKEN -> errorIsinTaken
        ErrorCodes.NOT_IN_EUROS -> errorNotInEuros
        ErrorCodes.INVALID_UNITS -> errorUnits
        ErrorCodes.INVALID_PRICE -> errorPrice
        ErrorCodes.FUTURE_DATE -> errorFutureDate
        ErrorCodes.EXECUTED_AFTER_SETTLED -> errorExecutedAfterSettled
        ErrorCodes.NOT_ENOUGH_UNITS -> errorNotEnoughUnits
        ErrorCodes.ORDER_REPEATED -> errorOrderRepeated
        ErrorCodes.CONFLICT -> errorConflict
        ErrorCodes.NOT_FOUND -> errorNotFound
        ErrorCodes.INVALID_REQUEST -> errorInvalidRequest
        ErrorCodes.UNAUTHORIZED -> sessionExpired
        else -> errorUnexpected
    }
