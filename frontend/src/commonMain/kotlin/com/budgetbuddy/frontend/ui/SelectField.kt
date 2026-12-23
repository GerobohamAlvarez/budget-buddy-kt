package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette

/** How a [SelectField] looks. */
enum class SelectLook {
    /** With its label above, for a form. */
    FIELD,

    /** Short, for the filters: with nothing chosen it says its label. */
    PILL,

    /** Inside a table: it looks like text until something is missing. */
    CELL,
}

/** Choice of one of [options] (value to text). Opens with the mouse or with Enter. */
@Composable
fun <T> SelectField(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    look: SelectLook = SelectLook.FIELD,
    error: String? = null,
    placeholder: String = "",
    leading: (@Composable () -> Unit)? = null,
) {
    val palette = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.first == selected }?.second ?: placeholder
    val field = look == SelectLook.FIELD
    val missing = look == SelectLook.CELL && selected == null
    val shape = if (field) FieldShape else PillShape
    // A filter in use stands out on a phone, where the list does not leave room to explain it.
    val filled = look == SelectLook.PILL && selected != null && LocalNarrow.current
    val color =
        when {
            filled -> palette.onPrimary
            missing -> palette.warning
            field && options.none { it.first == selected } -> palette.textMuted
            enabled -> palette.text
            else -> palette.textMuted
        }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (field) Muted(label)
        BoxWithConstraints {
            Row(
                Modifier
                    .then(if (field) Modifier.fillMaxWidth() else Modifier.widthIn(max = 200.dp))
                    .heightIn(min = if (field) 56.dp else 48.dp)
                    .clip(shape)
                    .background(
                        when {
                            filled -> palette.primary
                            look == SelectLook.CELL -> Color.Transparent
                            else -> palette.control
                        },
                    ).border(
                        1.5.dp,
                        when {
                            missing -> palette.warning
                            error != null -> palette.danger
                            else -> Color.Transparent
                        },
                        shape,
                    ).clickable(enabled, role = Role.DropdownList) { open = true }
                    .testTag(tag)
                    .semantics { contentDescription = "$label: $current" }
                    .padding(horizontal = if (look == SelectLook.CELL && !missing) 0.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!missing) leading?.invoke()
                Text(
                    if (look == SelectLook.PILL && selected == null) label else current,
                    Modifier.weight(1f, fill = field),
                    color = color,
                    fontSize = 15.sp,
                    fontWeight = if (look == SelectLook.CELL && !missing) FontWeight.Normal else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                GlyphIcon(Glyph.EXPAND, 16.dp, color)
            }
            DropdownMenu(
                open,
                { open = false },
                Modifier.widthIn(min = if (field) maxWidth else 200.dp).heightIn(max = 440.dp),
                shape = FieldShape,
                containerColor = palette.control,
            ) {
                options.forEach { (value, text) ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text,
                                color = palette.text,
                                fontSize = 15.sp,
                                fontWeight = if (value == selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                        onClick = {
                            open = false
                            onSelect(value)
                        },
                        modifier = Modifier.testTag("$tag-$value"),
                    )
                }
            }
        }
        error?.let { Text(it, Modifier.testTag("$tag-error"), fontSize = 13.sp, color = palette.danger) }
    }
}
