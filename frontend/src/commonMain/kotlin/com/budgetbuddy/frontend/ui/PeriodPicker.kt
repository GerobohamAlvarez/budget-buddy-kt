package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Period
import com.budgetbuddy.frontend.theme.LocalPalette

/** `Diciembre 2026`, `12 meses`, `2025` or `3 mar 2025 – 9 abr 2025`. */
@Composable
fun Period.label(): String {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    return when (this) {
        is Period.Month -> formats.month(month)
        Period.YearToDate -> texts.thisYear
        Period.LastYear -> texts.twelveMonths
        Period.All -> texts.everything
        is Period.Between -> year ?: "${formats.shortDay(from)} – ${formats.shortDay(to)}"
    }
}

/** The periods that are asked for most; none is marked while there are other dates. */
@Composable
fun PeriodPills(
    state: AppState,
    period: Period,
    onChange: (Period) -> Unit,
    tag: String = "period",
) {
    val texts = LocalTexts.current
    val periods =
        mapOf(
            MONTH to Period.Month(state.today.take(7)),
            "year" to Period.YearToDate,
            "twelve" to Period.LastYear,
            "all" to Period.All,
        )
    val selected = if (period is Period.Month) MONTH else periods.entries.firstOrNull { it.value == period }?.key
    Pills<String?>(
        periods.keys.zip(listOf(texts.month, texts.thisYear, texts.twelveMonths, texts.everything)),
        selected,
        { onChange(periods.getValue(it.orEmpty())) },
        tag,
    )
}

/**
 * Says the [period] and opens the way to any other, with the arrows to the one before and the one after if it goes by
 * months or years. Without room for [PeriodPills], they go inside.
 */
@Composable
fun PeriodSwitch(
    state: AppState,
    period: Period,
    onChange: (Period) -> Unit,
    tag: String = "period",
    pillsInside: Boolean = false,
    arrows: Boolean = true,
) {
    val texts = LocalTexts.current
    val steps = arrows && period.step(1) != null
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (steps) {
            RoundButton(Glyph.PREVIOUS, texts.previousPeriod, "$tag-previous", { period.step(-1)?.let(onChange) })
        }
        PeriodButton(state, period, onChange, tag, pillsInside)
        if (steps) RoundButton(Glyph.NEXT, texts.nextPeriod, "$tag-next", { period.step(1)?.let(onChange) })
    }
}

/** With [onlyIcon], for where the pills are already at its side. */
@Composable
fun PeriodButton(
    state: AppState,
    period: Period,
    onChange: (Period) -> Unit,
    tag: String = "period",
    pillsInside: Boolean = false,
    onlyIcon: Boolean = false,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    val label = period.label()
    var open by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    Box {
        if (onlyIcon) {
            RoundButton(Glyph.CALENDAR, "${texts.choosePeriod}: $label", tag, { open = true })
        } else {
            Row(
                Modifier
                    // As tall as the filters at its side.
                    .heightIn(min = if (pillsInside) 48.dp else 44.dp)
                    .clip(PillShape)
                    .background(palette.control)
                    .clickable(role = Role.DropdownList) { open = true }
                    .testTag(tag)
                    .semantics(mergeDescendants = true) { contentDescription = "${texts.choosePeriod}: $label" }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    label,
                    Modifier.widthIn(min = if (period is Period.Month) 118.dp else 0.dp),
                    color = palette.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                GlyphIcon(Glyph.EXPAND, 16.dp, palette.text)
            }
        }
        DropdownMenu(open, { open = false }, shape = FieldShape, containerColor = palette.control) {
            PeriodMenu(state, period, tag, pillsInside, {
                open = false
                typing = true
            }) {
                open = false
                onChange(it)
            }
        }
    }
    if (typing) {
        DatesDialog(state, period, tag) {
            typing = false
            it?.let(onChange)
        }
    }
}

private const val MONTH = "month"
private val MONTH_WIDTH = 82.dp

/** The months of a year, with the way to the other years, to the whole year and to any dates. */
@Composable
private fun PeriodMenu(
    state: AppState,
    period: Period,
    tag: String,
    pillsInside: Boolean,
    onDates: () -> Unit,
    onChoose: (Period) -> Unit,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    val shown = period.from(state.today) ?: state.today
    var year by remember { mutableIntStateOf(shown.take(4).toInt()) }
    Column(
        Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (pillsInside) {
            PeriodPills(state, period, onChoose, "$tag-pill")
            HorizontalDivider(Modifier.width(MONTH_WIDTH * 4), color = palette.track)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoundButton(Glyph.PREVIOUS, texts.previousYear, "$tag-previous-year", { year-- })
            Text(
                year.toString(),
                Modifier.widthIn(min = 70.dp).testTag("$tag-year"),
                color = palette.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            RoundButton(Glyph.NEXT, texts.nextYear, "$tag-next-year", { year++ })
        }
        (1..12).chunked(4).forEach { row ->
            Row {
                row.forEach { number ->
                    val month = Period.Month("$year-${number.toString().padStart(2, '0')}")
                    MonthCell(texts.monthNames[number - 1], month.month, month == period, "$tag-month-$number") {
                        onChoose(month)
                    }
                }
            }
        }
        LinkButton(texts.wholeYear(year), { onChoose(Period.yearOf(year)) }, "$tag-whole-year")
        HorizontalDivider(Modifier.width(MONTH_WIDTH * 4), color = palette.track)
        LinkButton(texts.betweenDates, onDates, "$tag-dates")
    }
}

@Composable
private fun MonthCell(
    name: String,
    month: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val description = LocalFormats.current.month(month)
    Text(
        name.take(3),
        Modifier
            .width(MONTH_WIDTH)
            .padding(3.dp)
            .clip(PillShape)
            .background(if (selected) palette.primary else Color.Transparent)
            .selectable(selected, role = Role.Button, onClick = onClick)
            .testTag(tag)
            .semantics { contentDescription = description }
            .padding(vertical = 10.dp),
        color = if (selected) palette.onPrimary else palette.text,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun DatesDialog(
    state: AppState,
    period: Period,
    tag: String,
    onClose: (Period?) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var from by remember { mutableStateOf(period.from(state.today)?.let(formats::date).orEmpty()) }
    var to by remember { mutableStateOf(formats.date(minOf(period.to(state.today), state.today))) }
    var checked by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val first = formats.readDate(from)
    val last = formats.readDate(to)

    fun submit() {
        checked = true
        if (first != null && last != null && first <= last) onClose(Period.Between(first, last))
    }
    FormDialog(texts.betweenDates, submission, { onClose(null) }, ::submit, texts.see) {
        DateField(
            state,
            texts.fromDay,
            from,
            { from = it },
            "$tag-from",
            error = texts.errorDate(formats.date(state.today)).takeIf { checked && first == null },
            onSubmit = ::submit,
        )
        DateField(
            state,
            texts.toDay,
            to,
            { to = it },
            "$tag-to",
            error =
                when {
                    !checked -> null
                    last == null -> texts.errorDate(formats.date(state.today))
                    first != null && first > last -> texts.errorDatesOrder
                    else -> null
                },
            onSubmit = ::submit,
        )
    }
}
