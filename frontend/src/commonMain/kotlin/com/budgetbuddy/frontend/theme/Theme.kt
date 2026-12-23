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
import com.budgetbuddy.frontend.resources.space_grotesk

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

/** Colours of the design. The sidebar and the gold of the logo are the same in both themes. */
data class Palette(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val inputBorder: Color,
    val text: Color,
    val textMuted: Color,
    val accent: Color,
    val expense: Color,
    val danger: Color,
    val dangerSurface: Color,
    val warningText: Color,
    val warningSurface: Color,
    val warningBorder: Color,
    val successSurface: Color,
    val successBorder: Color,
) {
    val sidebar: Color get() = Color(0xFF0B1F3A)
    val sidebarText: Color get() = Color(0xFFE5E7EB)
    val brand: Color get() = Color(0xFF1F5AA6)
    val gold: Color get() = Color(0xFFE0A030)
}

private val LightPalette =
    Palette(
        background = Color(0xFFF3F6F9),
        surface = Color.White,
        surfaceAlt = Color(0xFFF9FAFB),
        border = Color(0xFFE5E7EB),
        inputBorder = Color(0xFFD1D5DB),
        text = Color(0xFF0B1F3A),
        textMuted = Color(0xFF4B5563),
        accent = Color(0xFF1F5AA6),
        expense = Color(0xFFB54708),
        danger = Color(0xFFB91C1C),
        dangerSurface = Color(0xFFFEF2F2),
        warningText = Color(0xFF7C2D12),
        warningSurface = Color(0xFFFFF7ED),
        warningBorder = Color(0xFFFDBA74),
        successSurface = Color(0xFFF0FDF4),
        successBorder = Color(0xFF86EFAC),
    )

private val DarkPalette =
    Palette(
        background = Color(0xFF07111F),
        surface = Color(0xFF101D30),
        surfaceAlt = Color(0xFF16263D),
        border = Color(0xFF24364F),
        inputBorder = Color(0xFF3A4F6D),
        text = Color(0xFFF1F5F9),
        textMuted = Color(0xFFA9B7C9),
        accent = Color(0xFF7FB2F0),
        expense = Color(0xFFF5A15B),
        danger = Color(0xFFFCA5A5),
        dangerSurface = Color(0xFF3B1518),
        warningText = Color(0xFFFED7AA),
        warningSurface = Color(0xFF3A2413),
        warningBorder = Color(0xFF9A5B23),
        successSurface = Color(0xFF10301F),
        successBorder = Color(0xFF2F7D4F),
    )

val LocalPalette = staticCompositionLocalOf { LightPalette }
val LocalHeadingFont = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

@Composable
fun BudgetBuddyTheme(
    mode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val dark = if (mode == ThemeMode.SYSTEM) isSystemInDarkTheme() else mode == ThemeMode.DARK
    val palette = if (dark) DarkPalette else LightPalette
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val body = FontFamily(WEIGHTS.map { Font(Res.font.inter, it, variationSettings = variation(it)) })
    val heading = FontFamily(WEIGHTS.map { Font(Res.font.space_grotesk, it, variationSettings = variation(it)) })
    val colors =
        base.copy(
            primary = palette.brand,
            onPrimary = Color.White,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            onSurfaceVariant = palette.textMuted,
            outline = palette.inputBorder,
            error = palette.danger,
        )
    CompositionLocalProvider(LocalPalette provides palette, LocalHeadingFont provides heading) {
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
