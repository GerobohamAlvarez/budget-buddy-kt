package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.frontend.screens.TRANSFER
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.categoryColor
import com.budgetbuddy.frontend.theme.tint

/** The icons of the app, as lines on a square of 24 by 24. */
enum class Glyph(
    val lines: String,
) {
    DASHBOARD("M4 4h7v7H4z M13 4h7v7h-7z M4 13h7v7H4z M13 13h7v7h-7z"),
    TRANSACTIONS("M8 6h12 M8 12h12 M8 18h12 M4 6h.01 M4 12h.01 M4 18h.01"),
    BANK("M4 9l8-5 8 5z M6 9v8 M12 9v8 M18 9v8 M4 20h16"),
    TAG("M4 4h8l8 8-8 8-8-8z M8.5 8.5h.01"),
    REPEAT("M4 12a8 8 0 0 1 13.7-5.6L20 9 M20 4v5h-5 M20 12a8 8 0 0 1-13.7 5.6L4 15 M4 20v-5h5"),
    PIE("M12 4a8 8 0 1 0 8 8h-8z M15 4.6A8 8 0 0 1 19.4 9H15z"),
    FLAG("M6 21V4 M6 5h12l-3 4 3 4H6"),
    FILE("M6 3h9l4 4v14H6z M14 3v5h5"),
    USER("M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M5 20c1-4 4-5 7-5s6 1 7 5"),
    LOG_OUT("M10 4H5v16h5 M14 8l5 4-5 4 M19 12H9"),
    MENU("M4 7h16 M4 12h16 M4 17h16"),
    ADD("M12 5v14 M5 12h14"),
    BACK("M4 12h16 M10 6l-6 6 6 6"),
    PREVIOUS("M15 5l-7 7 7 7"),
    NEXT("M9 5l7 7-7 7"),
    EXPAND("M6 9l6 6 6-6"),
    SEARCH("M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14z M16 16l4 4"),
    CLOSE("M6 6l12 12 M18 6L6 18"),
    EYE("M2 12c3-5 6-7 10-7s7 2 10 7c-3 5-6 7-10 7s-7-2-10-7z M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z"),
    EYE_OFF("M2 12c3-5 6-7 10-7s7 2 10 7c-3 5-6 7-10 7s-7-2-10-7z M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6z M4 4l16 16"),
    CALENDAR("M4 6h16v14H4z M4 10h16 M8 3v4 M16 3v4"),
    COPY("M9 9h11v11H9z M5 15H4V4h11v1"),
    CHECK("M5 12.5l4.5 4.5L19 7"),
    WARNING("M12 4l9 16H3z M12 10v4 M12 17h.01"),
    DOWN("M12 5v14 M6 13l6 6 6-6"),
    UP("M12 19V5 M6 11l6-6 6 6"),
    TREND("M4 17l5-6 4 3 7-9"),
    TRANSFER("M4 9h15l-4-4 M20 15H5l4 4"),
    ARCHIVE("M4 5h16v4H4z M6 9v10h12V9 M10 13h4"),
    CHAT("M4 5h16v11H9l-5 4z"),
    CARD("M3 6h18v12H3z M3 10h18 M7 15h3"),
    CASH("M3 7h18v10H3z M12 14a2 2 0 1 0 0-4 2 2 0 0 0 0 4z"),
    SAVINGS("M12 4v11 M7 10l5 5 5-5 M5 20h14"),
    CART("M3 4h2l2.4 11h10.2L20 7H6 M9 19.5h.01 M16 19.5h.01"),
    HOUSE("M4 11l8-7 8 7 M6 10v10h12V10"),
    PLAY("M8 5l11 7-11 7z"),
    SHIRT("M8 4L3 8l3 3 1-1v10h10V10l1 1 3-3-5-4-4 2z"),
    BUS("M5 5h14v12H5z M5 12h14 M8 20v-3 M16 20v-3"),
    CROSS("M12 5v14 M5 12h14"),
    BRIEFCASE("M4 8h16v11H4z M9 8V5h6v3 M4 13h16"),
    DUMBBELL("M3 12h18 M6 8v8 M18 8v8"),
    BOLT("M13 3L6 13h6l-1 8 7-10h-6z"),
    SCREEN("M4 5h16v11H4z M9 20h6"),
    PIN("M12 21c4-5 6-8 6-11a6 6 0 0 0-12 0c0 3 2 6 6 11z M12 12a2 2 0 1 0 0-4 2 2 0 0 0 0 4z"),
    GIFT(
        "M4 9h16v4H4z M6 13v7h12v-7 M12 9v11 M12 9c-5 0-5-5-2-5 1.5 0 2 2 2 5z M12 9c5 0 " +
            "5-5 2-5-1.5 0-2 2-2 5z",
    ),
    BOOK("M12 6c-2-1.5-5-2-8-2v14c3 0 6 .5 8 2 2-1.5 5-2 8-2V4c-3 0-6 .5-8 2z M12 6v14"),
    CAR("M4 16v-4l2-6h12l2 6v4z M4 12h16 M7 19v-3 M17 19v-3"),
    REFUND("M9 5L4 10l5 5 M4 10h10a5 5 0 0 1 0 10h-3"),
    SHIELD("M12 3l7 3v5c0 5-3 8-7 10-4-2-7-5-7-10V6z M9 12l2 2 4-4"),
    DOTS("M5 12h.01 M12 12h.01 M19 12h.01"),
    ;

    companion object {
        /** The icons of the categories, by the name they are stored with. */
        val ofCategories: Map<String, Glyph> =
            linkedMapOf(
                "food" to CART,
                "home" to HOUSE,
                "leisure" to PLAY,
                "clothes" to SHIRT,
                "transport" to BUS,
                "health" to CROSS,
                "work" to BRIEFCASE,
                "sport" to DUMBBELL,
                "energy" to BOLT,
                "screen" to SCREEN,
                "travel" to PIN,
                "gift" to GIFT,
                "education" to BOOK,
                "car" to CAR,
                "refund" to REFUND,
                "other" to DOTS,
            )

        /** The icons of the savings goals, by the name they are stored with. */
        val ofGoals: Map<String, Glyph> =
            linkedMapOf("flag" to FLAG, "savings" to CASH, "shield" to SHIELD) +
                listOf(
                    "home",
                    "car",
                    "travel",
                    "gift",
                    "education",
                    "health",
                    "work",
                    "screen",
                    "leisure",
                    "sport",
                    "clothes",
                ).associateWith(ofCategories::getValue)
    }
}

/** Decoration: what it means is always said by the text next to it, or by the button that has it. */
@Composable
fun GlyphIcon(
    glyph: Glyph,
    size: Dp = 20.dp,
    color: Color = LocalPalette.current.text,
) {
    val path = remember(glyph) { PathParser().parsePathString(glyph.lines).toPath() }
    Canvas(Modifier.size(size)) {
        val unit = this.size.width / 24f
        scale(unit, unit, Offset.Zero) {
            drawPath(path, color, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** An icon on a round background with its colour; without [color] it is neutral. */
@Composable
fun Disc(
    glyph: Glyph,
    color: Color? = null,
    size: Dp = 44.dp,
) {
    val palette = LocalPalette.current
    Box(
        Modifier.size(size).background(color?.tint() ?: palette.control, CircleShape),
        contentAlignment = Alignment.Center,
    ) { GlyphIcon(glyph, size * 0.45f, color ?: palette.text) }
}

/** In place of the icon of a row while the user marks several. */
@Composable
fun MarkDisc(marked: Boolean) {
    val palette = LocalPalette.current
    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        val look =
            if (marked) {
                Modifier.background(palette.primary, CircleShape)
            } else {
                Modifier.border(2.dp, palette.textMuted, CircleShape)
            }
        Box(Modifier.size(28.dp).then(look), contentAlignment = Alignment.Center) {
            if (marked) GlyphIcon(Glyph.CHECK, 16.dp, palette.onPrimary)
        }
    }
}

/** The icon of a category in its colour; without one, that of a transfer. */
@Composable
fun CategoryDisc(
    category: CategoryDto?,
    size: Dp = 44.dp,
) {
    if (category == null) return Disc(Glyph.TRANSFER, size = size)
    Disc(Glyph.ofCategories[category.icon] ?: Glyph.DOTS, categoryColor(category.color, LocalPalette.current), size)
}
