package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.client.request.get

import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.theme.LocalPalette

/** Sidebar and, next to it, the current page in a column that scrolls. */
@Composable
fun AppLayout(
    state: AppState,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row {
        Sidebar(state)
        // A new scroll position for each page.
        key(state.page) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 28.dp, top = 28.dp, bottom = 40.dp)
                    .widthIn(max = 1160.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun Sidebar(state: AppState) {
    val texts = LocalTexts.current
    Column(
        Modifier
            .width(232.dp)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 28.dp)
            .semantics { contentDescription = texts.navigation },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.padding(start = 14.dp, bottom = 24.dp)) { Brand() }
        Page.entries.filter { it != Page.PROFILE }.forEach { NavItem(state, it) }
        Spacer(Modifier.height(16.dp))
        NavItem(state, Page.PROFILE)
        NavText(texts.logout, Glyph.LOG_OUT, selected = false, tag = "logout", onClick = state::signOut)
    }
}

/** The icon of each page in the menu. */
val Page.glyph: Glyph
    get() =
        when (this) {
            Page.DASHBOARD -> Glyph.DASHBOARD
            Page.TRANSACTIONS -> Glyph.TRANSACTIONS
            Page.ACCOUNTS -> Glyph.BANK
            Page.CATEGORIES -> Glyph.TAG
            Page.RECURRING -> Glyph.REPEAT
            Page.BUDGETS -> Glyph.PIE
            Page.IMPORT -> Glyph.FILE
            Page.PROFILE -> Glyph.USER
        }

@Composable
private fun NavItem(
    state: AppState,
    page: Page,
) {
    val title = page.title(LocalTexts.current)
    NavText(title, page.glyph, state.page == page, "nav-${page.name.lowercase()}") { state.open(page) }
}

@Composable
private fun NavText(
    text: String,
    glyph: Glyph,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val color = if (selected) palette.text else palette.textMuted
    Row(
        Modifier
            .fillMaxWidth()
            .clip(PillShape)
            .background(if (selected) palette.control else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .testTag(tag)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlyphIcon(glyph, 20.dp, color)
        Text(text, color = color, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
