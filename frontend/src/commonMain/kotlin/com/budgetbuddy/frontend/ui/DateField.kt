package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.calendarWeeks
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.i18n.weekFrom
import com.budgetbuddy.frontend.theme.LocalPalette

/** A date that is typed, or chosen in a calendar. [value] is what the user typed, in their own format. */
@Composable
fun DateField(
    state: AppState,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    onSubmit: (() -> Unit)? = null,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var open by remember { mutableStateOf(false) }
    LabeledField(label, value, onValueChange, tag, modifier, error = error, onSubmit = onSubmit, trailing = {
        Box {
            FieldButton(Glyph.CALENDAR, "${texts.openCalendar}: $label", "$tag-calendar") { open = true }
            DropdownMenu(
                open,
                { open = false },
                shape = FieldShape,
                containerColor = LocalPalette.current.control,
            ) {
                MonthDays(formats.readDate(value), state.today, state.preferences.firstDayOfWeek, tag) {
                    open = false
                    onValueChange(formats.date(it))
                }
            }
        }
    })
}

private val DAY_SIZE = 40.dp

@Composable
private fun MonthDays(
    selected: String?,
    today: String,
    firstDayOfWeek: String,
    tag: String,
    onChoose: (String) -> Unit,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    var month by remember { mutableStateOf((selected ?: today).take(7)) }
    Column(
        Modifier.padding(horizontal = 14.dp, vertical = 6.dp).width(DAY_SIZE * 7),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MonthSwitch(month, { month = it }, "$tag-")
        Row {
            weekFrom(firstDayOfWeek).forEach { day ->
                Box(Modifier.size(DAY_SIZE, 24.dp), contentAlignment = Alignment.Center) {
                    Muted(texts.dayNames[day].take(2), size = 13.sp)
                }
            }
        }
        calendarWeeks(month, firstDayOfWeek).forEach { week ->
            Row {
                week.forEach { date ->
                    if (date == null) {
                        Spacer(Modifier.size(DAY_SIZE))
                    } else {
                        Day(date, date == selected, today, tag) { onChoose(date) }
                    }
                }
            }
        }
        LinkButton(texts.today, { onChoose(today) }, "$tag-today")
    }
}

@Composable
private fun Day(
    date: String,
    selected: Boolean,
    today: String,
    tag: String,
    onClick: () -> Unit,
) {
    val palette = LocalPalette.current
    val description = LocalFormats.current.day(date, today)
    val number = date.takeLast(2).toInt()
    Box(
        Modifier
            .size(DAY_SIZE)
            .padding(2.dp)
            .clip(CircleShape)
            .background(if (selected) palette.primary else Color.Transparent)
            .border(1.5.dp, if (date == today && !selected) palette.textMuted else Color.Transparent, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("$tag-day-$number")
            .semantics {
                contentDescription = description
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        CellText(
            number.toString(),
            color = if (selected) palette.onPrimary else palette.text,
            weight = if (selected || date == today) FontWeight.Bold else FontWeight.Normal,
        )
    }
}
