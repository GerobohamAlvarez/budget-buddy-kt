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
    val monthNames: List<String>
}

val LocalTexts = staticCompositionLocalOf<Texts> { SpanishTexts }
