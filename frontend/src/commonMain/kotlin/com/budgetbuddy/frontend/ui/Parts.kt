package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.plusMonths
import com.budgetbuddy.frontend.screens.place
import com.budgetbuddy.frontend.screens.tone
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.categoryColor
import com.budgetbuddy.frontend.theme.tint

/**
 * Title of a page with its explanation, and its [actions] on the right. On a computer, [tabs] go instead of the explanation, with
 * [aside] at the end of their line.
 */
@Composable
fun PageHeader(
    title: String,
    subtitle: String,
    tabs: (@Composable () -> Unit)? = null,
    aside: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    if (aside != null && tabs != null && !LocalNarrow.current) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PageHeader(title, "", actions = actions)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { tabs() }
                aside()
            }
        }
        return
    }
    val narrow = LocalNarrow.current
    Row(
        Modifier.heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (narrow) 8.dp else 12.dp),
    ) {
        LocalBack.current?.let {
            RoundButton(Glyph.BACK, LocalTexts.current.back, "back", it, background = Color.Transparent)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (tabs == null) 4.dp else 8.dp)) {
            Heading(title, size = if (narrow) 28.sp else 36.sp)
            when {
                narrow -> {}

                tabs != null -> {
                    tabs()
                }

                subtitle.isNotEmpty() -> {
                    Muted(subtitle, size = 15.sp)
                }
            }
        }
        actions()
    }
}

/** The main button of a page: on a phone, only [short]. */
@Composable
fun NewButton(
    text: String,
    short: String,
    tag: String,
    onClick: () -> Unit,
) {
    val described = Modifier.testTag(tag).semantics { contentDescription = text }
    if (LocalNarrow.current) SecondaryButton(short, onClick, described) else PrimaryButton(text, onClick, described)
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
            .clip(PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .semantics { contentDescription = description }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        color = if (danger) palette.danger else palette.text,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
    )
}

/** The [cells] next to each other, or on a phone one below the other. With [sameHeight], they cannot have a select inside. If it [fills], they take what is left of the page. */
@Composable
fun SideBySide(
    vararg cells: Pair<Float, @Composable (Modifier) -> Unit>,
    sameHeight: Boolean = false,
    fills: Boolean = false,
    stacks: Boolean = LocalNarrow.current,
) {
    if (stacks) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            cells.forEach { (_, cell) -> cell(Modifier.fillMaxWidth()) }
        }
        return
    }
    val height =
        when {
            fills -> Modifier.fillsPage()
            sameHeight -> Modifier.height(IntrinsicSize.Max)
            else -> Modifier
        }
    Row(height, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        cells.forEach { (weight, cell) ->
            cell(if (sameHeight || fills) Modifier.weight(weight).fillMaxHeight() else Modifier.weight(weight))
        }
    }
}

/** The two halves of a dialog: next to each other on a computer, so that all of it is in sight. */
@Composable
fun TwoColumns(
    first: @Composable ColumnScope.() -> Unit,
    second: @Composable ColumnScope.() -> Unit,
) {
    if (LocalNarrow.current) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            first()
            second()
        }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp), content = first)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp), content = second)
    }
}

private val CARD_WIDTH = 300.dp

/** The [items] as cards of the same width: [most] in each row, or those that fit. */
@Composable
fun <T> CardGrid(
    items: List<T>,
    most: Int,
    card: @Composable (T, Modifier) -> Unit,
) {
    BoxWithConstraints {
        val perRow = (maxWidth / CARD_WIDTH).toInt().coerceIn(1, most)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items.chunked(perRow).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEach { card(it, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** What a [ListRow] does when it is clicked: [description] says it to a screen reader. */
class RowAction(
    val tag: String,
    val description: String,
    val onClick: () -> Unit,
)

/** The whole element is a button that does [action], if there is one. A screen reader reads all its texts. */
@Composable
fun Modifier.actsAs(action: RowAction?): Modifier =
    if (action == null) {
        this
    } else {
        clip(FieldShape)
            .clickable(onClickLabel = action.description, role = Role.Button, onClick = action.onClick)
            .testTag(action.tag)
    }

/** An icon, a title with a line below, and something on the right. The row of every list of the app. */
@Composable
fun ListRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: RowAction? = null,
    icon: @Composable () -> Unit,
    badge: @Composable () -> Unit = {},
    muted: Boolean = false,
    below: @Composable () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val palette = LocalPalette.current
    Row(
        modifier
            .bleed(10.dp)
            .fillMaxWidth()
            .actsAs(action)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        icon()
        Column(Modifier.weight(1f)) {
            // With no room for both, the badge goes below instead of breaking the title.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                CellText(
                    title,
                    color = if (muted) palette.textMuted else palette.text,
                    weight = FontWeight.SemiBold,
                    size = 16.sp,
                )
                badge()
            }
            if (subtitle.isNotEmpty()) Muted(subtitle)
            below()
        }
        trailing()
    }
}

/** An amount at the end of a row. */
@Composable
fun RowAmount(
    text: String,
    color: Color = LocalPalette.current.text,
) = CellText(text, color = color, weight = FontWeight.SemiBold, lines = 1, size = 16.sp)

/** The mark of a row that opens something. */
@Composable
fun Chevron() = GlyphIcon(Glyph.NEXT, 18.dp, LocalPalette.current.textMuted)

/** Lets a row be wider than its panel, so its text stays in line with the title and its background does not. */
private fun Modifier.bleed(by: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = by.roundToPx()
        if (!constraints.hasBoundedWidth) {
            val free = measurable.measure(constraints)
            return@layout layout(free.width, free.height) { free.place(0, 0) }
        }
        val width = constraints.maxWidth + 2 * extra
        val row = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(row.width - 2 * extra, row.height) { row.place(-extra, 0) }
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
    Row(modifier.fillMaxWidth().background(palette.control, PillShape).padding(4.dp)) {
        options.forEach { (value, text) ->
            val current = value == selected
            Text(
                text,
                Modifier
                    .weight(1f)
                    .clip(PillShape)
                    .background(if (current) palette.primary else Color.Transparent)
                    .selectable(current, role = Role.RadioButton) { onSelect(value) }
                    .testTag("$tag-$value")
                    .padding(vertical = 10.dp),
                color = if (current) palette.onPrimary else palette.textMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

/** Choice of what a chart shows: quieter than [Segmented]. */
@Composable
fun <T> Pills(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tag: String,
) {
    val palette = LocalPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { (value, text) ->
            val current = value == selected
            Text(
                text,
                Modifier
                    .clip(PillShape)
                    .background(if (current) palette.track else Color.Transparent)
                    .selectable(current, role = Role.RadioButton) { onSelect(value) }
                    .testTag("$tag-$value")
                    .padding(horizontal = 18.dp, vertical = 9.dp),
                color = if (current) palette.text else palette.textMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/** Choice of one of the [colors], as `#1F5AA6`. */
@Composable
fun ColorPicker(
    label: String,
    colors: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    val palette = LocalPalette.current
    PickerRow(label) {
        colors.forEach { hex ->
            val current = hex == selected
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (current) palette.text else Color.Transparent, CircleShape)
                    .selectable(current, role = Role.RadioButton) { onSelect(hex) }
                    .semantics { contentDescription = "$label $hex" }
                    .testTag("color-$hex")
                    .padding(5.dp)
                    .background(categoryColor(hex, palette), CircleShape),
            )
        }
    }
}

/** Choice of one of the [icons], shown in its [color]. */
@Composable
fun IconPicker(
    label: String,
    names: Map<String, String>,
    selected: String,
    color: Color,
    icons: Map<String, Glyph> = Glyph.ofCategories,
    onSelect: (String) -> Unit,
) = PickerRow(label) {
    icons.forEach { (icon, glyph) ->
        val current = icon == selected
        Box(
            Modifier
                .clip(CircleShape)
                .selectable(current, role = Role.RadioButton) { onSelect(icon) }
                .semantics { contentDescription = "$label: ${names[icon] ?: icon}" }
                .testTag("icon-$icon"),
        ) { Disc(glyph, color.takeIf { current }) }
    }
}

@Composable
private fun PickerRow(
    label: String,
    options: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Muted(label)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options()
        }
    }
}

/** Column of a [DataTable]: its title and its share of the width. */
class TableColumn(
    val title: String,
    val weight: Float,
    val alignEnd: Boolean = false,
)

/** Table with a header; [cell] draws each cell. If it [scrolls], its header stays; it needs a known height. */
@Composable
fun <T> DataTable(
    columns: List<TableColumn>,
    rows: List<T>,
    rowTag: (T) -> String,
    modifier: Modifier = Modifier,
    scrolls: Boolean = false,
    cell: @Composable (row: T, column: Int) -> Unit,
) {
    val palette = LocalPalette.current
    Column(modifier) {
        Row(Modifier.padding(vertical = 10.dp)) {
            columns.forEach {
                Text(
                    it.title,
                    Modifier.weight(it.weight).padding(end = 12.dp),
                    color = palette.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = if (it.alignEnd) TextAlign.End else TextAlign.Start,
                )
            }
        }
        val lines: @Composable () -> Unit = {
            rows.forEach { row ->
                HorizontalDivider(color = palette.track)
                Row(
                    Modifier.testTag(rowTag(row)).padding(vertical = 10.dp),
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
        if (scrolls) ScrollArea(Modifier.weight(1f)) { lines() } else lines()
    }
}

@Composable
fun CellText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalPalette.current.text,
    weight: FontWeight = FontWeight.Normal,
    lines: Int = 2,
    size: TextUnit = 14.sp,
) {
    Text(
        text,
        modifier,
        color = color,
        fontSize = size,
        fontWeight = weight,
        maxLines = lines,
        overflow = TextOverflow.Ellipsis,
    )
}

enum class Tone { NEUTRAL, GOOD, WARNING, BAD, INFO }

@Composable
fun Tone.color(): Color {
    val palette = LocalPalette.current
    return when (this) {
        Tone.NEUTRAL -> palette.textMuted
        Tone.GOOD -> palette.positive
        Tone.WARNING -> palette.warning
        Tone.BAD -> palette.danger
        Tone.INFO -> palette.info
    }
}

/** Short label that stands out, like the state of a row. */
@Composable
fun Badge(
    text: String,
    tone: Tone = Tone.NEUTRAL,
    modifier: Modifier = Modifier,
) {
    val color = tone.color()
    Text(
        text,
        modifier
            .background(if (tone == Tone.NEUTRAL) LocalPalette.current.control else color.tint(), PillShape)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        color = color,
        fontSize = 12.sp,
        lineHeight = 18.sp,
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
    val fill =
        when (tone) {
            Tone.GOOD -> palette.positiveFill
            Tone.WARNING -> palette.warningFill
            else -> tone.color()
        }
    ShareBar(percentage / 100f, fill, Modifier.semantics { contentDescription = description })
}

/** Bar with its part [share] of [color], from 0 to 1. */
@Composable
fun ShareBar(
    share: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(3.dp)
    Box(modifier.fillMaxWidth().height(6.dp).background(LocalPalette.current.track, shape)) {
        Box(Modifier.fillMaxWidth(share.coerceIn(0f, 1f)).height(6.dp).background(color, shape))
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
    tagPrefix: String = "",
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        RoundButton(
            Glyph.PREVIOUS,
            texts.previousMonth,
            "${tagPrefix}previous-month",
            { onChange(plusMonths(month, -1)) },
        )
        Text(
            LocalFormats.current.month(month),
            Modifier.widthIn(min = 130.dp).testTag("${tagPrefix}month"),
            color = palette.text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        RoundButton(Glyph.NEXT, texts.nextMonth, "${tagPrefix}next-month", { onChange(plusMonths(month, 1)) })
    }
}
