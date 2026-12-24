package com.budgetbuddy.frontend.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

import com.budgetbuddy.api.SpendingToReviewDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.Formats
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.ui.CategoryDisc
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.fillsPage

/** The expenses that may not be needed, the dearest in a year first. */
@Composable
fun ReviewPanel(state: AppState) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    Loaded(state, load = { state.api.spendingToReview() }) { review ->
        Panel(Modifier.fillsPage(), texts.toReview, spacing = 4.dp, scrolls = true) {
            if (review.items.isEmpty()) {
                EmptyState(texts.nothingToReview, texts.nothingToReviewNote)
            } else {
                Muted(texts.toReviewNote)
            }
            review.items.forEachIndexed { index, item ->
                ListRow(
                    item.description,
                    texts.reasonOf(item, formats, state.today),
                    Modifier.testTag("review-$index"),
                    icon = { CategoryDisc(item.category) },
                ) {
                    val amount = formats.money(item.yearlyMinor)
                    RowAmount(if (item.reason == "duplicated") amount else texts.inAYear(amount))
                }
            }
        }
    }
}

private fun Texts.reasonOf(
    item: SpendingToReviewDto,
    formats: Formats,
    today: String,
): String {
    val amount = formats.money(item.amountMinor)
    return when (item.reason) {
        "price_rise" -> priceRose(formats.money(item.previousMinor ?: item.amountMinor), amount)
        "fee" -> bankFee(item.times)
        "duplicated" -> maybeTwice(formats.day(item.lastOn, today))
        else -> everyMonth(amount)
    }
}
