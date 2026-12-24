package com.budgetbuddy.frontend

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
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
import com.budgetbuddy.frontend.screens.TransactionDialog
import com.budgetbuddy.frontend.screens.TransactionsScreen
import com.budgetbuddy.frontend.theme.BudgetBuddyTheme
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.AppLayout
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.NARROW_BELOW
import com.budgetbuddy.frontend.ui.NoticeBar
import com.budgetbuddy.frontend.ui.PAGE_HEIGHT
import com.budgetbuddy.frontend.ui.SMALLEST_SCALE

/** The whole app: the login without a session, and the pages behind it with one. */
@Composable
fun App(platform: ClientPlatform) {
    val state = remember(platform) { AppState(platform) }
    BudgetBuddyTheme(state.theme) {
        CompositionLocalProvider(LocalTexts provides state.language.texts, LocalFormats provides state.formats) {
            BoxWithConstraints(Modifier.fillMaxSize().background(LocalPalette.current.background)) {
                val narrow = maxWidth < NARROW_BELOW
                // Only in its own window: in a browser it would move the places a screen reader is told.
                val fits = state.installation != null && !narrow
                val scale = if (!fits) 1f else (maxHeight / PAGE_HEIGHT).coerceIn(SMALLEST_SCALE, 1f)
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalNarrow provides narrow,
                    LocalDensity provides Density(density.density * scale, density.fontScale),
                ) {
                    if (state.token == null) {
                        AuthScreen(state)
                    } else {
                        AppLayout(state) {
                            Loaded(state, state.token, load = { state.loadProfile() }) {
                                CurrentPage(state)
                                if (state.recording) Recording(state)
                            }
                        }
                        NoticeBar(state, Modifier.align(Alignment.BottomCenter))
                    }
                }
            }
        }
    }
}

/** The form of a new transaction, over whatever page is in sight. */
@Composable
private fun Recording(state: AppState) {
    val texts = LocalTexts.current
    var choices by remember { mutableStateOf<Pair<List<AccountDto>, List<CategoryDto>>?>(null) }
    LaunchedEffect(Unit) {
        state.attempt { choices = state.api.accounts() to state.api.categories() }?.let {
            state.recording = false
            state.tell(Notice(texts.error(it)))
        }
    }
    choices?.let { (accounts, categories) ->
        TransactionDialog(state, null, accounts, categories) { changed ->
            state.recording = false
            if (changed) state.reload()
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
