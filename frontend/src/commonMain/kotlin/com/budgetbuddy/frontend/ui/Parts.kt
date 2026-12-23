package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.plusMonths
import com.budgetbuddy.frontend.theme.LocalPalette

/** Title of a page with its explanation, and its [actions] on the right. */
@Composable
fun PageHeader(
    title: String,
    subtitle: String,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Heading(title)
            Muted(subtitle, size = 15.sp)
        }
        actions()
    }
}

/** What a page shows when it has no data, and what to do about it. */
@Composable
fun EmptyState(
    title: String,
    note: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 36.dp, horizontal = 20.dp).testTag("empty"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = LocalPalette.current.text)
        Muted(note)
        action()
    }
}

/** Text that acts as a button. [description] tells apart several with the same text. */
@Composable
fun LinkButton(
    text: String,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    description: String = text,
    danger: Boolean = false,
) {
    val palette = LocalPalette.current
    Text(
        text,
        modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .semantics { contentDescription = description }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        color = if (danger) palette.danger else palette.accent,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
    )
}

/** Choice between a few options, all in sight. */
@Composable
fun <T> Segmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    Row(
        modifier.fillMaxWidth().background(palette.border, RoundedCornerShape(10.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { (value, text) ->
            val current = value == selected
            Text(
                text,
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (current) palette.surface else Color.Transparent)
                    .selectable(current, role = Role.RadioButton) { onSelect(value) }
                    .testTag("$tag-$value")
                    .padding(vertical = 10.dp),
                color = if (current) palette.text else palette.textMuted,
                fontSize = 14.sp,
                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Square with the colour of a category. */
@Composable
fun Swatch(
    hex: String,
    size: Dp = 12.dp,
) {
    Box(Modifier.size(size).background(colorOf(hex), RoundedCornerShape(size / 3)))
}

/** `#1F5AA6` as a colour. */
fun colorOf(hex: String): Color = Color(0xFF000000 or hex.removePrefix("#").toLong(16))

/** Choice of one of the [colors], as `#1F5AA6`. */
@Composable
fun ColorPicker(
    label: String,
    colors: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val palette = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.text)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            colors.forEach { hex ->
                val current = hex == selected
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(2.dp, if (current) palette.text else Color.Transparent, RoundedCornerShape(10.dp))
                        .selectable(current, role = Role.RadioButton) { onSelect(hex) }
                        .semantics { contentDescription = "$label $hex" }
                        .testTag("color-$hex")
                        .padding(6.dp),
                ) { Swatch(hex, 26.dp) }
            }
        }
    }
}

/** Column of a [DataTable]: its title and its share of the width. */
class TableColumn(
    val title: String,
    val weight: Float,
    val alignEnd: Boolean = false,
)

/** Table with a header; [cell] draws each cell. */
@Composable
fun <T> DataTable(
    columns: List<TableColumn>,
    rows: List<T>,
    rowTag: (T) -> String,
    cell: @Composable (row: T, column: Int) -> Unit,
) {
    val palette = LocalPalette.current
    Column {
        Row(Modifier.background(palette.surfaceAlt).padding(horizontal = 16.dp, vertical = 12.dp)) {
            columns.forEach {
                Text(
                    it.title.uppercase(),
                    Modifier.weight(it.weight).padding(end = 12.dp),
                    color = palette.textMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = if (it.alignEnd) TextAlign.End else TextAlign.Start,
                )
            }
        }
        rows.forEach { row ->
            HorizontalDivider(color = palette.border)
            Row(
                Modifier.testTag(rowTag(row)).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                columns.forEachIndexed { index, column ->
                    Box(
                        Modifier.weight(column.weight).padding(end = 12.dp),
                        if (column.alignEnd) Alignment.CenterEnd else Alignment.CenterStart,
                    ) { cell(row, index) }
                }
            }
        }
    }
}

@Composable
fun CellText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalPalette.current.text,
    weight: FontWeight = FontWeight.Normal,
    lines: Int = 2,
) {
    Text(
        text,
        modifier,
        color = color,
        fontSize = 14.sp,
        fontWeight = weight,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
    )
}

enum class Tone { NEUTRAL, GOOD, WARNING, BAD }

/** Short label that stands out, like the state of a budget. */
@Composable
fun Badge(
    text: String,
    tone: Tone = Tone.NEUTRAL,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val (background, color) =
        when (tone) {
            Tone.NEUTRAL -> palette.surfaceAlt to palette.textMuted
            Tone.GOOD -> palette.successSurface to palette.text
            Tone.WARNING -> palette.warningSurface to palette.warningText
            Tone.BAD -> palette.dangerSurface to palette.danger
        }
    Text(
        text,
        modifier.background(background, RoundedCornerShape(99.dp)).padding(horizontal = 10.dp, vertical = 3.dp),
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Bar filled up to [percentage]; over 100 it stays full. */
@Composable
fun ProgressBar(
    percentage: Int,
    tone: Tone,
    description: String,
) {
    val palette = LocalPalette.current
    val color =
        when (tone) {
            Tone.BAD -> palette.danger
            Tone.WARNING -> palette.gold
            else -> palette.accent
        }
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(palette.border)
            .semantics { contentDescription = description },
    ) {
        val filled = percentage.coerceIn(0, 100) / 100f
        Box(Modifier.fillMaxWidth(filled).height(8.dp).background(color, RoundedCornerShape(4.dp)))
    }
}

/** Checkbox with its text; both can be clicked. */
@Composable
fun CheckRow(
    text: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    tag: String,
    enabled: Boolean = true,
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .toggleable(checked, enabled, Role.Checkbox, onValueChange = onChange)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(checked, null, Modifier.padding(6.dp), enabled)
        if (text.isNotEmpty()) Text(text, color = LocalPalette.current.text, fontSize = 14.sp)
    }
}

/** The month in sight, with buttons to the previous and the next one. */
@Composable
fun MonthSwitch(
    month: String,
    onChange: (String) -> Unit,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SecondaryButton(
            "‹",
            { onChange(plusMonths(month, -1)) },
            Modifier.testTag("previous-month").semantics { contentDescription = texts.previousMonth },
        )
        Text(
            LocalFormats.current.month(month),
            Modifier.widthIn(min = 130.dp).testTag("month"),
            color = palette.text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        SecondaryButton(
            "›",
            { onChange(plusMonths(month, 1)) },
            Modifier.testTag("next-month").semantics { contentDescription = texts.nextMonth },
        )
    }
}
