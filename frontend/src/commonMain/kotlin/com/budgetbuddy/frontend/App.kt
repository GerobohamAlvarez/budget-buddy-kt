package com.budgetbuddy.frontend

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.screens.AuthScreen
import com.budgetbuddy.frontend.theme.BudgetBuddyTheme
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.AppLayout
import com.budgetbuddy.frontend.ui.Heading

/** The whole app: the login without a session, and the pages behind it with one. */
@Composable
fun App(platform: ClientPlatform) {
    val state = remember(platform) { AppState(platform) }
    BudgetBuddyTheme(state.theme) {
        CompositionLocalProvider(LocalTexts provides state.language.texts, LocalFormats provides state.formats) {
            Box(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                if (state.token == null) {
                    AuthScreen(state)
                } else {
                    AppLayout(state) { Heading(state.page.title(LocalTexts.current)) }
                }
            }
        }
    }
}
