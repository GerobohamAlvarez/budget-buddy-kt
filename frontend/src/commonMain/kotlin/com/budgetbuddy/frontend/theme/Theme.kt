package com.budgetbuddy.frontend.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font

import com.budgetbuddy.frontend.resources.Res
import com.budgetbuddy.frontend.resources.inter

enum class ThemeMode(
    val code: String,
) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    ;

    companion object {
        fun of(code: String?): ThemeMode = entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

/** Colours of the design: neutral surfaces, so the only strong colours are those of the data. */
data class Palette(
    val dark: Boolean,
    val background: Color,
    val surface: Color,
    /** Fields, secondary buttons and what is selected. */
    val control: Color,
    /** Dividers and the empty part of a bar. */
    val track: Color,
    val text: Color,
    val textMuted: Color,
    /** The main button, and what goes on it. */
    val primary: Color,
    val onPrimary: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color,
    val info: Color,
    /** Of a bar: brighter than the ones of the texts, that need more contrast. */
    val positiveFill: Color = positive,
    val warningFill: Color = warning,
)

internal val LightPalette =
    Palette(
        dark = false,
        background = Color.White,
        surface = Color(0xFFF5F5F6),
        control = Color(0xFFE6E6EA),
        track = Color(0xFFDEDEE3),
        text = Color.Black,
        textMuted = Color(0xFF55555C),
        primary = Color.Black,
        onPrimary = Color.White,
        positive = Color(0xFF08682F),
        warning = Color(0xFF8A4B00),
        danger = Color(0xFFC4281B),
        info = Color(0xFF2347A6),
        positiveFill = Color(0xFF12924A),
        warningFill = Color(0xFFC87400),
    )

internal val DarkPalette =
    Palette(
        dark = true,
        background = Color.Black,
        surface = Color(0xFF141416),
        control = Color(0xFF232327),
        track = Color(0xFF2B2B2F),
        text = Color.White,
        textMuted = Color(0xFFA6A6AC),
        primary = Color.White,
        onPrimary = Color.Black,
        positive = Color(0xFF3DDC84),
        warning = Color(0xFFFFB938),
        danger = Color(0xFFFF6B5E),
        info = Color(0xFF7FA6FF),
    )

val LocalPalette = staticCompositionLocalOf { LightPalette }

@Composable
fun BudgetBuddyTheme(
    mode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val dark = if (mode == ThemeMode.SYSTEM) isSystemInDarkTheme() else mode == ThemeMode.DARK
    val palette = if (dark) DarkPalette else LightPalette
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val body = FontFamily(WEIGHTS.map { Font(Res.font.inter, it, variationSettings = variation(it)) })
    val colors =
        base.copy(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            onSurfaceVariant = palette.textMuted,
            outline = palette.track,
            error = palette.danger,
        )
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colors, typography = typography(body), content = content)
    }
}

private fun variation(weight: FontWeight) = FontVariation.Settings(FontVariation.weight(weight.weight))

private val WEIGHTS = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

private fun typography(font: FontFamily): Typography {
    val base = Typography()
    return base.copy(
        bodyLarge = base.bodyLarge.copy(fontFamily = font, letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = font, letterSpacing = 0.sp),
        bodySmall = base.bodySmall.copy(fontFamily = font, letterSpacing = 0.sp),
        titleMedium = base.titleMedium.copy(fontFamily = font, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(fontFamily = font, letterSpacing = 0.sp),
        labelMedium = base.labelMedium.copy(fontFamily = font, letterSpacing = 0.sp),
        labelSmall = base.labelSmall.copy(fontFamily = font, letterSpacing = 0.sp),
    )
}
