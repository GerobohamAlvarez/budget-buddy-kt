package com.budgetbuddy.frontend

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.theme.BudgetBuddyTheme
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.ThemeMode
import com.budgetbuddy.frontend.ui.Brand
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.SecondaryButton

/** What the installed app shows while its database starts, or the [problem] if it does not. */
@Composable
fun StartScreen(
    texts: Texts,
    theme: ThemeMode,
    problem: String? = null,
    onRetry: () -> Unit = {},
    onRecover: (() -> Unit)? = null,
) = BudgetBuddyTheme(theme) {
    CompositionLocalProvider(LocalTexts provides texts) {
        Box(
            Modifier.fillMaxSize().background(LocalPalette.current.background).padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Brand()
                if (problem == null) {
                    Muted(texts.starting)
                } else {
                    ErrorBanner(problem)
                    onRecover?.let { Muted(texts.recoverNote) }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PrimaryButton(texts.retry, onRetry, Modifier.testTag("start-retry"))
                        onRecover?.let { SecondaryButton(texts.recover, it, Modifier.testTag("start-recover")) }
                    }
                }
            }
        }
    }
}
