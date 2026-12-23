package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.theme.LocalPalette

/**
 * Choice of one of [options] (value to text), with its label above. Opens with the mouse or with Enter.
 *
 * @param compact without the label in sight, to use it inside a table.
 */
@Composable
fun <T> SelectField(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
) {
    val palette = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.first == selected }?.second.orEmpty()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!compact) Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.text)
        BoxWithConstraints {
            OutlinedButton(
                { open = true },
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (compact) 38.dp else 56.dp)
                    .testTag(tag)
                    .semantics { contentDescription = "$label: $current" },
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.inputBorder),
                contentPadding = PaddingValues(horizontal = if (compact) 10.dp else 16.dp),
            ) {
                Text(
                    current,
                    Modifier.weight(1f),
                    color = if (enabled) palette.text else palette.textMuted,
                    fontSize = if (compact) 14.sp else 15.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Arrow()
            }
            DropdownMenu(
                open,
                { open = false },
                Modifier.widthIn(min = maxWidth).heightIn(max = 360.dp),
                containerColor = palette.surface,
                border = BorderStroke(1.dp, palette.border),
            ) {
                options.forEach { (value, text) ->
                    DropdownMenuItem(
                        text = { Text(text, color = palette.text, fontSize = 15.sp) },
                        onClick = {
                            open = false
                            onSelect(value)
                        },
                        modifier = Modifier.testTag("$tag-$value"),
                    )
                }
            }
        }
    }
}

/** Drawn, because the fonts of the app do not have it. */
@Composable
private fun Arrow() {
    val color = LocalPalette.current.textMuted
    Canvas(Modifier.padding(start = 8.dp).size(10.dp, 6.dp)) {
        val path =
            Path().apply {
                lineTo(size.width / 2, size.height)
                lineTo(size.width, 0f)
            }
        drawPath(path, color, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
