package com.budgetbuddy.frontend.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error

/** Shows what [load] returned: first a loading text, and an error with a retry button if it failed. */
@Composable
fun <T : Any> Loaded(
    state: AppState,
    vararg keys: Any?,
    load: suspend () -> T,
    content: @Composable (T) -> Unit,
) {
    val texts = LocalTexts.current
    var loaded by remember { mutableStateOf<T?>(null) }
    var failure by remember { mutableStateOf<Exception?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt, *keys) {
        failure = state.attempt { loaded = load() }
    }
    val current = loaded
    when {
        failure != null -> {
            ErrorBanner(failure?.let { texts.error(it) }.orEmpty())
            SecondaryButton(texts.retry, { attempt++ }, Modifier.testTag("retry"))
        }

        current == null -> {
            Muted(texts.loading, Modifier.testTag("loading"))
        }

        else -> {
            content(current)
        }
    }
}
