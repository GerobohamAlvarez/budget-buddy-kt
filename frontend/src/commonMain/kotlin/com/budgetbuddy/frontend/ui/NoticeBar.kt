package com.budgetbuddy.frontend.ui

import kotlinx.coroutines.delay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider

import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette

/** What has just been done, for a few seconds, with a button to undo it if that can be done. */
@Composable
fun NoticeBar(
    state: AppState,
    modifier: Modifier = Modifier,
) {
    val notice = state.notice ?: return
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    val submission = rememberSubmission(state)
    LaunchedEffect(notice, submission.running) {
        if (submission.running) return@LaunchedEffect
        delay(if (notice.undo == null) READ_MS else DECIDE_MS)
        state.tell(null)
    }

    fun undo(action: suspend () -> Unit) =
        submission.run(Notice(texts.undone)) {
            action()
            state.reload()
        }
    // The colours of the page the other way round, so it stands out over any panel.
    Row(
        modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = if (LocalNarrow.current) BAR_HEIGHT else 24.dp)
            .background(palette.text, PillShape)
            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
            .testTag("notice"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            submission.failure?.let { texts.error(it) } ?: notice.text,
            Modifier.weight(1f, fill = false).semantics { liveRegion = LiveRegionMode.Polite },
            color = palette.background,
            fontSize = 15.sp,
        )
        notice.undo?.let { action ->
            Text(
                texts.undo,
                Modifier
                    .clip(PillShape)
                    .clickable(!submission.running, role = Role.Button) { undo(action) }
                    .testTag("undo")
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                color = palette.background,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline,
            )
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) { state.tell(null) }
                .testTag("dismiss-notice")
                .semantics { contentDescription = texts.dismiss },
            contentAlignment = Alignment.Center,
        ) { GlyphIcon(Glyph.CLOSE, 16.dp, palette.background) }
    }
}

/** [content] over the page, at the bottom of the window, wherever the page is scrolled to. */
@Composable
fun BottomPopup(content: @Composable () -> Unit) {
    val margin = with(LocalDensity.current) { (if (LocalNarrow.current) BAR_HEIGHT else 24.dp).roundToPx() }
    val position =
        remember(margin) {
            object : PopupPositionProvider {
                override fun calculatePosition(
                    anchorBounds: IntRect,
                    windowSize: IntSize,
                    layoutDirection: LayoutDirection,
                    popupContentSize: IntSize,
                ) = IntOffset(
                    (windowSize.width - popupContentSize.width) / 2,
                    windowSize.height - popupContentSize.height - margin,
                )
            }
        }
    Popup(position, content = content)
}

private const val READ_MS = 4_000L
private const val DECIDE_MS = 10_000L
