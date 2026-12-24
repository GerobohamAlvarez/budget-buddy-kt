package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

import com.budgetbuddy.api.TransactionFilterDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.categoryColor
import com.budgetbuddy.frontend.ui.Chevron
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.RowAction
import com.budgetbuddy.frontend.ui.color
import com.budgetbuddy.frontend.ui.glyph

private class MoreData(
    val accounts: Int,
    val categories: Int,
    val pending: Int,
    val goals: Int,
    val funds: Int,
)

/** On a phone, the pages that do not fit in the bar. */
@Composable
fun MoreScreen(state: AppState) {
    val texts = LocalTexts.current
    PageHeader(texts.more, "")
    Loaded(
        state,
        load = {
            coroutineScope {
                val accounts = async { state.api.accounts() }
                val categories = async { state.api.categories() }
                val pending = async { state.api.transactions(TransactionFilterDto(status = "pending"), 1) }
                val funds = async { state.api.portfolio() }
                val goals = async { state.api.savingsGoals() }
                MoreData(
                    accounts.await().count { !it.archived },
                    categories.await().size,
                    pending.await().total,
                    goals.await().count { it.completedOn == null },
                    funds.await().funds.size,
                )
            }
        },
    ) { data ->
        Panel(spacing = 4.dp) {
            PageRow(state, Page.ACCOUNTS, texts.activeCount(data.accounts), "#2E9BC9")
            PageRow(state, Page.INVESTMENTS, texts.fundCount(data.funds))
            PageRow(state, Page.CATEGORIES, texts.categoryCount(data.categories))
            PageRow(state, Page.RECURRING, texts.waitingCount(data.pending))
            PageRow(state, Page.GOALS, texts.goalCount(data.goals))
            PageRow(state, Page.IMPORT, texts.importSubtitle, "#1F5AA6")
        }
    }
    Panel(spacing = 4.dp) {
        PageRow(state, Page.PROFILE, state.profile?.name.orEmpty())
        ListRow(
            texts.logout,
            "",
            action = RowAction("logout", texts.logout, state::signOut),
            icon = { Disc(Glyph.LOG_OUT) },
        )
    }
}

@Composable
private fun PageRow(
    state: AppState,
    page: Page,
    note: String,
    color: String? = null,
) {
    val title = page.title(LocalTexts.current)
    ListRow(
        title,
        note,
        action = RowAction("nav-${page.name.lowercase()}", title) { state.open(page) },
        icon = { Disc(page.glyph, color?.let { categoryColor(it, LocalPalette.current) }) },
    ) { Chevron() }
}
