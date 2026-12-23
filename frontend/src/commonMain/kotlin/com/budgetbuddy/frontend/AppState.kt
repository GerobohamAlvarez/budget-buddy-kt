package com.budgetbuddy.frontend

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

import com.budgetbuddy.api.BudgetBuddyClient
import com.budgetbuddy.frontend.i18n.Formats
import com.budgetbuddy.frontend.i18n.Language
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.theme.ThemeMode

/** The pages behind the login, with their path in the address. */
enum class Page(
    val path: String,
    val title: (Texts) -> String,
) {
    DASHBOARD("/dashboard", Texts::dashboard),
    TRANSACTIONS("/transactions", Texts::transactions),
    ACCOUNTS("/accounts", Texts::accounts),
    CATEGORIES("/categories", Texts::categories),
    RECURRING("/recurring", Texts::recurring),
    BUDGETS("/budgets", Texts::budgets),
    IMPORT("/import", Texts::import),
    PROFILE("/profile", Texts::profile),
    ;

    companion object {
        fun of(location: String): Page = entries.firstOrNull { it.path == location.substringBefore('?') } ?: DASHBOARD
    }
}

/** State shared by every screen: session, preferences and current page. */
class AppState(
    private val platform: ClientPlatform,
) {
    var token: String? by mutableStateOf(platform.read(TOKEN))
        private set

    var language: Language by mutableStateOf(Language.of(platform.read(LANGUAGE)))
        private set

    var theme: ThemeMode by mutableStateOf(ThemeMode.of(platform.read(THEME)))
        private set

    var page: Page by mutableStateOf(Page.of(platform.location))
        private set

    val formats: Formats get() = Formats(language)

    val api = BudgetBuddyClient(platform.http, token = { token })

    init {
        platform.onLocationChange { page = Page.of(it) }
    }

    fun open(target: Page) {
        platform.location = target.path
        page = target
    }

    fun chooseLanguage(choice: Language) {
        language = choice
        platform.write(LANGUAGE, choice.code)
    }

    fun signOut() {
        token = null
        platform.write(TOKEN, null)
        open(Page.DASHBOARD)
    }

    private companion object {
        const val TOKEN = "bb.token"
        const val LANGUAGE = "bb.language"
        const val THEME = "bb.theme"
    }
}
