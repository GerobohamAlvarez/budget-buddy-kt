package com.budgetbuddy.frontend.ui

import kotlinx.coroutines.delay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.tint

val PillShape = RoundedCornerShape(24.dp)
val FieldShape = RoundedCornerShape(14.dp)
private val PanelShape = RoundedCornerShape(24.dp)

/** The logo with the name. */
@Composable
fun Brand(
    size: Dp = 26.dp,
    fontSize: TextUnit = 20.sp,
) {
    val palette = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.size(size)) {
            val unit = this.size.width / 26f

            fun bar(
                x: Float,
                height: Float,
                color: Color,
            ) = drawRoundRect(
                color,
                Offset(x * unit, (24f - height) * unit),
                Size(6f * unit, height * unit),
                CornerRadius(1.5f * unit),
            )
            bar(1f, 9f, palette.text)
            bar(10f, 14f, palette.text)
            bar(19f, 22f, palette.warning)
        }
        Heading("Budget Buddy", size = fontSize)
    }
}

@Composable
fun Heading(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 36.sp,
    color: Color = LocalPalette.current.text,
) {
    Text(
        text,
        modifier.semantics { heading() },
        color = color,
        fontSize = size,
        lineHeight = size * 1.15f,
        letterSpacing = (-0.02).em,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
fun Muted(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 14.sp,
    color: Color = LocalPalette.current.textMuted,
) {
    Text(text, modifier, color = color, fontSize = size, lineHeight = size * 1.45f)
}

/**
 * Box that groups a part of a page, with its [title] and what goes on the right of it.
 * If it [scrolls], its content moves under the title on a computer; it needs a known height.
 */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    title: String? = null,
    action: @Composable () -> Unit = {},
    spacing: Dp = 14.dp,
    scrolls: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(
                LocalPalette.current.surface,
                PanelShape,
            ).padding(if (LocalNarrow.current) 18.dp else 24.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        title?.let {
            Row(Modifier.heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
                Heading(it, Modifier.weight(1f), size = 21.sp)
                action()
            }
        }
        if (scrolls && !LocalNarrow.current) {
            ScrollArea(Modifier.weight(1f), spacing, content = content)
        } else {
            content()
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
) {
    val palette = LocalPalette.current
    PillButton(
        text,
        onClick,
        modifier,
        enabled,
        if (danger) DangerButton else palette.primary,
        if (danger) Color.White else palette.onPrimary,
    )
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
) {
    val palette = LocalPalette.current
    PillButton(text, onClick, modifier, enabled, palette.control, if (danger) palette.danger else palette.text)
}

/** White is read on it, in both themes. */
private val DangerButton = Color(0xFFC4281B)

@Composable
private fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    background: Color,
    color: Color,
) {
    val palette = LocalPalette.current
    Button(
        onClick,
        modifier.heightIn(min = 44.dp),
        enabled = enabled,
        shape = PillShape,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = background,
                contentColor = color,
                disabledContainerColor = palette.control,
                disabledContentColor = palette.textMuted,
            ),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}

/** Round button with only an icon; [description] says what it does. */
@Composable
fun RoundButton(
    glyph: Glyph,
    description: String,
    tag: String,
    onClick: () -> Unit,
    background: Color = LocalPalette.current.control,
) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { GlyphIcon(glyph, 18.dp) }
}

/** Small button with only an icon, inside a field. */
@Composable
fun FieldButton(
    glyph: Glyph,
    description: String,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { GlyphIcon(glyph, 20.dp, LocalPalette.current.textMuted) }
}

/**
 * Text field with its label above. Always single-line, so Tab moves to the next field.
 *
 * @param password hides what is typed, with a button to see it.
 * @param note what the field expects, until there is an [error].
 * @param startsFocused ready to type when it appears; not on a phone, where the keyboard would cover the form.
 */
@Composable
fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    password: Boolean = false,
    enabled: Boolean = true,
    error: String? = null,
    placeholder: String? = null,
    note: String? = null,
    keyboard: KeyboardType = KeyboardType.Text,
    startsFocused: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onSubmit: (() -> Unit)? = null,
) {
    val texts = LocalTexts.current
    var shown by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val takesFocus = startsFocused && !LocalNarrow.current
    LaunchedEffect(Unit) { if (takesFocus) focus.requestFocus() }
    val button =
        if (password) {
            {
                FieldButton(
                    if (shown) Glyph.EYE_OFF else Glyph.EYE,
                    if (shown) texts.hidePassword else texts.showPassword,
                    "$tag-show",
                ) { shown = !shown }
            }
        } else {
            trailing
        }
    val palette = LocalPalette.current
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val outline =
        when {
            error != null -> palette.danger
            focused -> palette.text
            else -> Color.Transparent
        }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Muted(label)
        TextField(
            value,
            onValueChange,
            Modifier
                .fillMaxWidth()
                .border(1.5.dp, outline, FieldShape)
                .focusRequester(focus)
                .testTag(tag)
                .semantics { contentDescription = label },
            enabled = enabled,
            singleLine = true,
            isError = error != null,
            shape = FieldShape,
            colors = fieldColors(),
            interactionSource = interactions,
            trailingIcon = button,
            placeholder = placeholder?.let { { Muted(it, size = 15.sp) } },
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
            visualTransformation =
                if (password &&
                    !shown
                ) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
            keyboardOptions =
                KeyboardOptions(
                    // The browser then treats the field as a password too.
                    keyboardType = if (password) KeyboardType.Password else keyboard,
                    imeAction = if (onSubmit == null) ImeAction.Next else ImeAction.Done,
                ),
            keyboardActions = KeyboardActions(onDone = onSubmit?.let { submit -> { submit() } }),
        )
        error?.let { Text(it, Modifier.testTag("$tag-error"), fontSize = 13.sp, color = palette.danger) }
            ?: note?.let { Muted(it, size = 13.sp) }
    }
}

@Composable
private fun fieldColors(): TextFieldColors {
    val palette = LocalPalette.current
    return TextFieldDefaults.colors(
        focusedTextColor = palette.text,
        unfocusedTextColor = palette.text,
        errorTextColor = palette.text,
        disabledTextColor = palette.textMuted,
        focusedContainerColor = palette.control,
        unfocusedContainerColor = palette.control,
        errorContainerColor = palette.control,
        disabledContainerColor = palette.control,
        cursorColor = palette.text,
        errorCursorColor = palette.text,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
    )
}

/** Text to take somewhere else, with a button inside to copy it. [name] says what it is. */
@Composable
fun CopyField(
    name: String,
    text: String,
    tag: String,
    onCopy: (String) -> Unit,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    var copies by remember { mutableIntStateOf(0) }
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copies) {
        if (copies == 0) return@LaunchedEffect
        copied = true
        delay(COPIED_MS)
        copied = false
    }
    Row(
        Modifier.fillMaxWidth().background(palette.control, FieldShape).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SelectionContainer(Modifier.weight(1f).padding(vertical = 12.dp)) {
            Text(text, Modifier.testTag(tag), color = palette.text, fontSize = 14.sp)
        }
        FieldButton(
            if (copied) Glyph.CHECK else Glyph.COPY,
            if (copied) texts.copied else "${texts.copy}: $name",
            "copy-$tag",
        ) {
            onCopy(text)
            copies++
        }
    }
}

private const val COPIED_MS = 2_000L

/** Field without a label in sight, for the search over a list. */
@Composable
fun SearchField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    BasicTextField(
        value,
        onValueChange,
        modifier
            .heightIn(min = 48.dp)
            .background(palette.control, PillShape)
            .border(1.5.dp, if (focused) palette.text else Color.Transparent, PillShape)
            .testTag(tag)
            .semantics { contentDescription = label },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, color = palette.text),
        cursorBrush = SolidColor(palette.text),
        interactionSource = interactions,
        decorationBox = { field ->
            Row(
                Modifier.padding(start = 18.dp, end = if (value.isEmpty()) 18.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlyphIcon(Glyph.SEARCH, 18.dp)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Muted(label, size = 15.sp)
                    field()
                }
                if (value.isNotEmpty()) {
                    FieldButton(Glyph.CLOSE, LocalTexts.current.clearSearch, "$tag-clear") { onValueChange("") }
                }
            }
        },
    )
}

/** Error of a whole form or page, announced by screen readers. */
@Composable
fun ErrorBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    Text(
        text,
        modifier
            .fillMaxWidth()
            .background(palette.danger.tint(), FieldShape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("error")
            .semantics { liveRegion = LiveRegionMode.Assertive },
        color = palette.text,
        fontSize = 14.sp,
    )
}
