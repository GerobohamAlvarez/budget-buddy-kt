package com.budgetbuddy.frontend

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.theme.BudgetBuddyTheme
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.ThemeMode
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.GlyphIcon
import com.budgetbuddy.frontend.ui.Tone
import com.budgetbuddy.frontend.ui.color

/** How the installed app is, for the first line of its menu next to the clock. */
class TrayStatus(
    val text: String,
    val tone: Tone,
    /** The data can be read and written. */
    val works: Boolean,
)

class TrayActions(
    val open: () -> Unit,
    val add: () -> Unit,
    val backUp: () -> Unit,
    val quit: () -> Unit,
)

/** The menu of the icon next to the clock. It fills its window, whose size does not depend on the text. */
@Composable
fun TrayMenu(
    texts: Texts,
    theme: ThemeMode,
    status: TrayStatus,
    actions: TrayActions,
) = BudgetBuddyTheme(theme) {
    CompositionLocalProvider(LocalTexts provides texts) {
        val palette = LocalPalette.current
        val shape = RoundedCornerShape(16.dp)
        Column(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(palette.surface)
                .border(1.dp, palette.track, shape)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(8.dp).background(status.tone.color(), CircleShape))
                Text(
                    status.text,
                    Modifier.testTag("tray-status"),
                    color = palette.textMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Option(Glyph.DASHBOARD, texts.trayOpen, "tray-open", onClick = actions.open)
            Option(Glyph.ADD, texts.trayAdd, "tray-add", status.works, actions.add)
            Option(Glyph.SHIELD, texts.trayBackUp, "tray-back-up", status.works, actions.backUp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 12.dp,
                        vertical = 4.dp,
                    ).height(1.dp)
                    .background(palette.track),
            )
            Option(Glyph.LOG_OUT, texts.trayQuit, "tray-quit", onClick = actions.quit)
        }
    }
}

@Composable
private fun Option(
    glyph: Glyph,
    text: String,
    tag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val touches = remember { MutableInteractionSource() }
    val hovered by touches.collectIsHoveredAsState()
    val focused by touches.collectIsFocusedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled && (hovered || focused)) palette.control else Color.Transparent)
            .hoverable(touches)
            .clickable(touches, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else DISABLED)
            .padding(horizontal = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlyphIcon(glyph, 18.dp)
        Text(text, color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

private const val DISABLED = 0.4f
