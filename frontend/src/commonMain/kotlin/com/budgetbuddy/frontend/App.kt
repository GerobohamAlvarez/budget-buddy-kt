package com.budgetbuddy.frontend

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.screens.AccountsScreen
import com.budgetbuddy.frontend.screens.AuthScreen
import com.budgetbuddy.frontend.screens.BudgetsScreen
import com.budgetbuddy.frontend.screens.CategoriesScreen
import com.budgetbuddy.frontend.screens.DashboardScreen
import com.budgetbuddy.frontend.screens.GoalsScreen
import com.budgetbuddy.frontend.screens.ImportScreen
import com.budgetbuddy.frontend.screens.InvestmentsScreen
import com.budgetbuddy.frontend.screens.MoreScreen
import com.budgetbuddy.frontend.screens.ProfileScreen
import com.budgetbuddy.frontend.screens.RecurringScreen
import com.budgetbuddy.frontend.screens.TransactionsScreen
import com.budgetbuddy.frontend.theme.BudgetBuddyTheme
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.AppLayout
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.NARROW_BELOW
import com.budgetbuddy.frontend.ui.NoticeBar

/** The whole app: the login without a session, and the pages behind it with one. */
@Composable
fun App(platform: ClientPlatform) {
    val state = remember(platform) { AppState(platform) }
    BudgetBuddyTheme(state.theme) {
        CompositionLocalProvider(LocalTexts provides state.language.texts, LocalFormats provides state.formats) {
            BoxWithConstraints(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                CompositionLocalProvider(LocalNarrow provides (maxWidth < NARROW_BELOW)) {
                    if (state.token == null) {
                        AuthScreen(state)
                    } else {
                        AppLayout(state) {
                            Loaded(state, state.token, load = { state.loadProfile() }) { CurrentPage(state) }
                        }
                        NoticeBar(state, Modifier.align(Alignment.BottomCenter))
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentPage(state: AppState) {
    when (state.page) {
        Page.TRANSACTIONS -> TransactionsScreen(state)
        Page.ACCOUNTS -> AccountsScreen(state)
        Page.CATEGORIES -> CategoriesScreen(state)
        Page.PROFILE -> ProfileScreen(state)
        Page.DASHBOARD -> DashboardScreen(state)
        Page.RECURRING -> RecurringScreen(state)
        Page.BUDGETS -> BudgetsScreen(state)
        Page.INVESTMENTS -> InvestmentsScreen(state)
        Page.GOALS -> GoalsScreen(state)
        Page.IMPORT -> ImportScreen(state)
        Page.MORE -> MoreScreen(state)
    }
}
