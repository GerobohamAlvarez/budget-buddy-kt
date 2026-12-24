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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.client.request.get

import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.screens.QuickTransaction
import com.budgetbuddy.frontend.theme.LocalPalette

/** The menu and the current page: at the side of a page that stays still on a computer, below one that scrolls on a phone. */
@Composable
fun AppLayout(
    state: AppState,
    content: @Composable () -> Unit,
) {
    if (LocalNarrow.current) {
        val back: (() -> Unit)? = if (state.page in IN_BAR) null else ({ state.open(Page.MORE) })
        CompositionLocalProvider(LocalBack provides back) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                val column = Modifier.weight(1f).widthIn(max = COLUMN_WIDTH).padding(horizontal = 16.dp)
                PageColumn(state, column, 14.dp, content)
                BottomBar(state)
            }
        }
    } else {
        Row {
            Sidebar(state)
            // A new page for each fund too.
            key(if (state.page == Page.INVESTMENTS) state.location else state.page) {
                StillPage(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 12.dp, end = 28.dp, top = 24.dp, bottom = 24.dp)
                        .widthIn(max = 1160.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun PageColumn(
    state: AppState,
    modifier: Modifier,
    spacing: Dp,
    content: @Composable () -> Unit,
) {
    // A new scroll position for each page, and for each fund.
    key(if (state.page == Page.INVESTMENTS) state.location else state.page) {
        Column(
            modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(top = 28.dp, bottom = 40.dp)
                .widthIn(max = 1160.dp),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) { content() }
    }
}

/** Room for the bar below, for what goes over it. */
val BAR_HEIGHT = 80.dp

private val IN_BAR = listOf(Page.DASHBOARD, Page.TRANSACTIONS, Page.BUDGETS, Page.MORE)

@Composable
private fun BottomBar(state: AppState) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    var recording by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .wrapContentWidth()
            .widthIn(max = COLUMN_WIDTH)
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .semantics { contentDescription = texts.navigation },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IN_BAR.forEachIndexed { index, page ->
            if (index == 2) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(palette.primary)
                        .clickable(role = Role.Button) { recording = true }
                        .testTag("bar-new")
                        .semantics { contentDescription = texts.newTransaction },
                    contentAlignment = Alignment.Center,
                ) { GlyphIcon(Glyph.ADD, 22.dp, palette.onPrimary) }
            }
            // A page of "More" keeps it marked.
            val selected = state.page == page || (page == Page.MORE && state.page !in IN_BAR)
            BarItem(page, selected) { state.open(page) }
        }
    }
    if (recording) QuickTransaction(state) { recording = false }
}

@Composable
private fun BarItem(
    page: Page,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val color = if (selected) palette.text else palette.textMuted
    Column(
        Modifier
            .widthIn(min = 48.dp)
            .clip(FieldShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .testTag("nav-${page.name.lowercase()}")
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        GlyphIcon(page.glyph, 22.dp, color)
        Text(
            page.title(LocalTexts.current),
            color = color,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun Sidebar(state: AppState) {
    val texts = LocalTexts.current
    Column(
        Modifier
            .width(248.dp)
            .fillMaxHeight()
            .padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 20.dp)
            .semantics { contentDescription = texts.navigation },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(Modifier.padding(start = 10.dp, bottom = 24.dp)) { Brand(size = 32.dp, fontSize = 23.sp) }
        // Only the pages scroll in a low window: the profile and the way out are always at hand.
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Page.entries.filter { it != Page.PROFILE && it != Page.MORE }.forEach { NavItem(state, it) }
        }
        Spacer(Modifier.height(8.dp))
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
            Page.INVESTMENTS -> Glyph.TREND
            Page.GOALS -> Glyph.FLAG
            Page.IMPORT -> Glyph.FILE
            Page.PROFILE -> Glyph.USER
            Page.MORE -> Glyph.MENU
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
