package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import com.budgetbuddy.api.CategoryComparisonDto
import com.budgetbuddy.api.MonthComparisonDto
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.CategoryDisc
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.DataTable
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.RowAmount
import com.budgetbuddy.frontend.ui.TableColumn
import com.budgetbuddy.frontend.ui.color

private const val SHOWN_MONTHS = 3

/** What was spent in each category this month, in the last ones and on average. */
@Composable
fun ComparisonPanel(
    comparison: MonthComparisonDto,
    month: String,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    if (comparison.categories.isEmpty()) {
        if (!LocalNarrow.current) Panel { EmptyState(texts.noSpending, "") }
        return
    }
    Panel(modifier, title = texts.comparison, spacing = 6.dp) {
        Muted(texts.comparisonNote(comparison.averagedMonths.size))
        if (LocalNarrow.current) {
            comparison.categories.forEach {
                ListRow(
                    it.category.name,
                    texts.averageOf(formats.money(it.averageMinor)),
                    Modifier.testTag("comparison-${it.category.name}"),
                    icon = { CategoryDisc(it.category) },
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        RowAmount(formats.money(it.amountMinor))
                        Difference(it)
                    }
                }
            }
            return@Panel
        }
        val shown = comparison.averagedMonths.takeLast(SHOWN_MONTHS)
        val columns =
            listOf(TableColumn(texts.category, 1.6f)) +
                (shown + month).map { TableColumn(formats.shortMonth(it), 1f, alignEnd = true) } +
                TableColumn(texts.average, 1f, alignEnd = true) +
                TableColumn(texts.difference, 1.1f, alignEnd = true)
        DataTable(columns, comparison.categories, {
            "comparison-${it.category.name}"
        }, Modifier.weight(1f), true) { row, column ->
            val earlier = row.earlierMinor.takeLast(SHOWN_MONTHS)
            when (column) {
                0 -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CategoryDisc(row.category, 32.dp)
                        CellText(row.category.name, weight = FontWeight.SemiBold)
                    }
                }

                in 1..earlier.size -> {
                    CellText(formats.money(earlier[column - 1]), color = LocalPalette.current.textMuted)
                }

                earlier.size + 1 -> {
                    CellText(formats.money(row.amountMinor), weight = FontWeight.SemiBold)
                }

                earlier.size + 2 -> {
                    CellText(formats.money(row.averageMinor))
                }

                else -> {
                    Difference(row)
                }
            }
        }
    }
}

/** How far a category is from its average: over it is worse, as all are expenses. */
@Composable
private fun Difference(row: CategoryComparisonDto) =
    SpendingDifference(row.category.name, row.amountMinor - row.averageMinor)

/** More than before is worse, as all are expenses. */
@Composable
fun SpendingDifference(
    category: String,
    difference: Long,
) {
    val palette = LocalPalette.current
    CellText(
        LocalFormats.current.money(difference, signed = true),
        Modifier.testTag("difference-$category"),
        color =
            when {
                difference > 0 -> palette.danger
                difference < 0 -> palette.positive
                else -> palette.textMuted
            },
        weight = FontWeight.SemiBold,
    )
}
