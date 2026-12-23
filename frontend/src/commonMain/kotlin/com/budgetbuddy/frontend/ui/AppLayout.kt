package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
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
                    .padding(horizontal = 28.dp, vertical = 32.dp)
                    .widthIn(max = 1160.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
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
            .width(248.dp)
            .fillMaxHeight()
            .background(LocalPalette.current.sidebar)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp)
            .semantics { contentDescription = texts.navigation },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp)) { Brand(34.dp, 21.sp) }
        Page.entries.filter { it != Page.PROFILE }.forEach { NavItem(state, it) }
        Spacer(Modifier.heightIn(min = 24.dp))
        NavItem(state, Page.PROFILE)
        NavText(texts.logout, selected = false, tag = "logout", onClick = state::signOut)
    }
}

@Composable
private fun NavItem(
    state: AppState,
    page: Page,
) {
    NavText(page.title(LocalTexts.current), state.page == page, "nav-${page.name.lowercase()}") { state.open(page) }
}

@Composable
private fun NavText(
    text: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    Text(
        text,
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) palette.brand else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .testTag(tag)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        color = if (selected) Color.White else palette.sidebarText,
        fontSize = 15.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
    )
}
