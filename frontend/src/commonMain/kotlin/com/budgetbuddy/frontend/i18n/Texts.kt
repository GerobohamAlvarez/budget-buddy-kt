package com.budgetbuddy.frontend.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class Language(
    val code: String,
    val label: String,
) {
    SPANISH("es", "Español"),
    ENGLISH("en", "English"),
    ;

    val texts: Texts get() = if (this == SPANISH) SpanishTexts else EnglishTexts

    companion object {
        fun of(code: String?): Language = entries.firstOrNull { it.code == code } ?: SPANISH
    }
}

/** Every text of the interface. A missing translation does not compile. */
interface Texts {
    val navigation: String
    val dashboard: String
    val transactions: String
    val accounts: String
    val categories: String
    val recurring: String
    val budgets: String
    val import: String
    val profile: String
    val logout: String
    val claim: String
    val claimDetail: String
    val localOnly: String
    val signIn: String
    val email: String
    val password: String
    val enter: String
    val language: String
    val noAccount: String
    val registerLink: String
    val createYourAccount: String
    val haveAccount: String
    val name: String
    val baseCurrency: String
    val createAccount: String
    val defaultCategoriesNote: String
    val required: String
    val loading: String
    val retry: String
    val save: String
    val saved: String
    val profileTitle: String
    val profileSubtitle: String
    val preferences: String
    val theme: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val dateFormat: String
    val dayMonthYear: String
    val monthDayYear: String
    val yearMonthDay: String
    val firstDayOfWeek: String
    val monday: String
    val saturday: String
    val sunday: String
    val baseCurrencyNote: String
    val sessionExpired: String
    val errorInvalidCredentials: String
    val errorEmailTaken: String
    val errorInvalidEmail: String
    val errorWeakPassword: String
    val errorInvalidName: String
    val errorCurrencyLocked: String
    val errorConflict: String
    val errorNotFound: String
    val errorInvalidRequest: String
    val errorNetwork: String
    val errorUnexpected: String
    val monthNames: List<String>
}

val LocalTexts = staticCompositionLocalOf<Texts> { SpanishTexts }
