package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.theme.LocalHeadingFont
import com.budgetbuddy.frontend.theme.LocalPalette

private val FieldShape = RoundedCornerShape(10.dp)

/** The logo with the name, for dark backgrounds. */
@Composable
fun Brand(
    size: Dp,
    fontSize: TextUnit,
) {
    val palette = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(Modifier.size(size)) {
            val unit = this.size.width / 32f

            fun bar(
                x: Float,
                y: Float,
                height: Float,
                color: Color,
            ) = drawRoundRect(
                color,
                Offset(x * unit, y * unit),
                Size(4.5f * unit, height * unit),
                CornerRadius(1.5f * unit),
            )
            drawRoundRect(palette.brand, cornerRadius = CornerRadius(9f * unit))
            bar(7.5f, 17f, 8f, Color.White)
            bar(13.75f, 12.5f, 12.5f, Color.White)
            bar(20f, 7f, 18f, palette.gold)
        }
        Text(
            buildAnnotatedString {
                append("Budget")
                withStyle(SpanStyle(color = palette.gold)) { append("Buddy") }
            },
            color = Color.White,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            fontFamily = LocalHeadingFont.current,
        )
    }
}

@Composable
fun Heading(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 32.sp,
    color: Color = LocalPalette.current.text,
) {
    Text(
        text,
        modifier.semantics { heading() },
        color = color,
        fontSize = size,
        lineHeight = size * 1.15f,
        fontWeight = FontWeight.Bold,
        fontFamily = LocalHeadingFont.current,
    )
}

@Composable
fun Muted(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 14.sp,
) {
    Text(text, modifier, color = LocalPalette.current.textMuted, fontSize = size, lineHeight = size * 1.5f)
}

/** White box that groups a part of a page. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    title: String? = null,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.border, shape)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        title?.let {
            Text(
                it,
                Modifier.semantics { heading() },
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = palette.text,
            )
        }
        content()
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
    val color = if (danger) Color(0xFFB91C1C) else LocalPalette.current.brand
    Button(
        onClick,
        modifier.heightIn(min = 44.dp),
        enabled = enabled,
        shape = FieldShape,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 18.dp),
    ) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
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
    OutlinedButton(
        onClick,
        modifier.heightIn(min = 44.dp),
        enabled = enabled,
        shape = FieldShape,
        border = BorderStroke(1.dp, palette.inputBorder),
        contentPadding = PaddingValues(horizontal = 18.dp),
    ) {
        Text(
            text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (danger) palette.danger else palette.text,
        )
    }
}

/** Text field with its label above. Always single-line, so Tab moves to the next field. */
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
    onSubmit: (() -> Unit)? = null,
) {
    val palette = LocalPalette.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.text)
        OutlinedTextField(
            value,
            onValueChange,
            Modifier.fillMaxWidth().testTag(tag).semantics { contentDescription = label },
            enabled = enabled,
            singleLine = true,
            isError = error != null,
            shape = FieldShape,
            placeholder = placeholder?.let { { Text(it, color = palette.textMuted, fontSize = 15.sp) } },
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, color = palette.text),
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions =
                KeyboardOptions(
                    // The browser then treats the field as a password too.
                    keyboardType = if (password) KeyboardType.Password else KeyboardType.Text,
                    imeAction = if (onSubmit == null) ImeAction.Next else ImeAction.Done,
                ),
            keyboardActions = KeyboardActions(onDone = onSubmit?.let { submit -> { submit() } }),
        )
        error?.let { Text(it, Modifier.testTag("$tag-error"), fontSize = 13.sp, color = palette.danger) }
    }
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
            .background(palette.dangerSurface, FieldShape)
            .border(1.dp, palette.danger, FieldShape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("error")
            .semantics { liveRegion = LiveRegionMode.Assertive },
        color = palette.danger,
        fontSize = 14.sp,
    )
}
