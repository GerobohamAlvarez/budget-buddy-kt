package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette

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
    LaunchedEffect(attempt, state.changes, *keys) {
        failure = state.attempt { loaded = load() }
    }
    val current = loaded
    when {
        failure != null -> {
            LoadError(failure?.let { texts.error(it) }.orEmpty()) { attempt++ }
        }

        current == null -> {
            Muted(texts.loading, Modifier.testTag("loading"))
        }

        else -> {
            content(current)
        }
    }
}

@Composable
private fun LoadError(
    reason: String,
    onRetry: () -> Unit,
) {
    val texts = LocalTexts.current
    Panel {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Disc(Glyph.WARNING, LocalPalette.current.warning, 56.dp)
            Heading(texts.loadFailed, size = 20.sp)
            Text(
                reason,
                Modifier
                    .widthIn(max = 420.dp)
                    .testTag("error")
                    .semantics { liveRegion = LiveRegionMode.Assertive },
                color = LocalPalette.current.textMuted,
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
            )
            PrimaryButton(texts.retry, onRetry, Modifier.testTag("retry"))
        }
    }
}
