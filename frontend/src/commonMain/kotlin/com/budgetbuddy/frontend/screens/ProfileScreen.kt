package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.launch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

import com.budgetbuddy.api.PreferencesDto
import com.budgetbuddy.api.ProfileDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.Language
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.ThemeMode
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.PageTabs
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.SideBySide

@Composable
fun ProfileScreen(state: AppState) {
    val texts = LocalTexts.current
    val profile = state.profile ?: return
    val installation = state.installation
    val tabs =
        listOfNotNull(
            ACCOUNT to texts.tabAccount,
            ABOUT to texts.tabAbout,
            PASSWORD to texts.password,
            ASSISTANTS to texts.assistants,
            (BACKUPS to texts.backups).takeIf { installation != null },
        )
    PageHeader(texts.profileTitle, texts.profileSubtitle, { PageTabs(state, Page.PROFILE, tabs) })
    val all = LocalNarrow.current
    val part = state.tabs[Page.PROFILE] ?: ACCOUNT
    if (all || part == ACCOUNT) {
        SideBySide(
            1f to { ProfilePanel(state, profile, it) },
            1f to { PreferencesPanel(state, profile, it) },
        )
    }
    if (all || part == ABOUT) AboutPanels(state)
    if (all || part == PASSWORD) PasswordPanel(state, Modifier.fillMaxWidth())
    if (all || part == ASSISTANTS) AssistantsPanel(state)
    if (installation != null && (all || part == BACKUPS)) BackupsPanel(state, installation)
}

private const val ACCOUNT = "account"
private const val ABOUT = "about"
private const val PASSWORD = "password"
internal const val ASSISTANTS = "assistants"
private const val BACKUPS = "backups"

@Composable
private fun ProfilePanel(
    state: AppState,
    profile: ProfileDto,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(profile.name) }
    var failure by remember { mutableStateOf<Exception?>(null) }
    var saved by remember { mutableStateOf(false) }

    fun save() {
        scope.launch {
            failure = state.attempt { state.rename(name) }
            saved = failure == null
        }
    }
    Panel(modifier, texts.profile) {
        LabeledField(
            texts.name,
            name,
            {
                name = it
                saved = false
            },
            "profile-name",
            error = failure?.let { texts.error(it) },
            onSubmit = ::save,
        )
        LabeledField(texts.email, profile.email, {}, "profile-email", enabled = false)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(texts.save, ::save, Modifier.testTag("profile-save"))
            if (saved) Muted(texts.saved, Modifier.testTag("profile-saved"))
        }
    }
}

/** Every choice applies and is saved at once. */
@Composable
private fun PreferencesPanel(
    state: AppState,
    profile: ProfileDto,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val scope = rememberCoroutineScope()
    val preferences = profile.preferences
    var failure by remember { mutableStateOf<Exception?>(null) }

    fun change(changed: PreferencesDto) {
        scope.launch { failure = state.attempt { state.changePreferences(changed) } }
    }
    Panel(modifier, texts.preferences) {
        failure?.let { ErrorBanner(texts.error(it)) }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SelectField(
                texts.language,
                Language.entries.map { it.code to it.label },
                preferences.language,
                { change(preferences.copy(language = it)) },
                "pref-language",
                Modifier.weight(1f),
            )
            SelectField(
                texts.theme,
                listOf(
                    ThemeMode.SYSTEM.code to texts.themeSystem,
                    ThemeMode.LIGHT.code to texts.themeLight,
                    ThemeMode.DARK.code to texts.themeDark,
                ),
                preferences.theme,
                { change(preferences.copy(theme = it)) },
                "pref-theme",
                Modifier.weight(1f),
            )
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SelectField(
                texts.dateFormat,
                listOf(
                    "dd/MM/yyyy" to texts.dayMonthYear,
                    "MM/dd/yyyy" to texts.monthDayYear,
                    "yyyy-MM-dd" to texts.yearMonthDay,
                ),
                preferences.dateFormat,
                { change(preferences.copy(dateFormat = it)) },
                "pref-date",
                Modifier.weight(1f),
            )
            SelectField(
                texts.firstDayOfWeek,
                listOf("monday" to texts.monday, "saturday" to texts.saturday, "sunday" to texts.sunday),
                preferences.firstDayOfWeek,
                { change(preferences.copy(firstDayOfWeek = it)) },
                "pref-week",
                Modifier.weight(1f),
            )
        }
        SelectField(
            texts.baseCurrency,
            currencyOptions(),
            preferences.baseCurrency,
            { change(preferences.copy(baseCurrency = it)) },
            "pref-currency",
            enabled = !profile.baseCurrencyLocked,
        )
        Muted(texts.baseCurrencyNote)
    }
}
