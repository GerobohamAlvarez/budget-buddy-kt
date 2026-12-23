package com.budgetbuddy.identity.events

import java.time.DayOfWeek
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.ValueObject

/** How the application looks for a user, and the currency of all their accounts. */
@Serializable
data class Preferences(
    val language: Language = Language.SPANISH,
    val baseCurrency: Currency = Currency.EUR,
    val dateFormat: DateFormat = DateFormat.DAY_MONTH_YEAR,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    val theme: Theme = Theme.SYSTEM,
) : ValueObject

enum class Language : ValueObject {
    SPANISH,
    ENGLISH,
}

enum class DateFormat : ValueObject {
    DAY_MONTH_YEAR,
    MONTH_DAY_YEAR,
    YEAR_MONTH_DAY,
}

enum class Theme : ValueObject {
    SYSTEM,
    LIGHT,
    DARK,
}
