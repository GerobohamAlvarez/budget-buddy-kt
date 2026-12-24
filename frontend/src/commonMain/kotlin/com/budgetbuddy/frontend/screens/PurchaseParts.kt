package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.frontend.i18n.Formats
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.RoundButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.color

/** A part of a purchase that goes to another category than the rest. */
data class PurchasePart(
    val categoryId: String? = null,
    val amount: String = "",
)

/**
 * The parts of a purchase besides the first one, that takes what is left, so they always add up to the total.
 *
 * @param rest what is left in cents; null if some amount is not valid yet.
 * @param restCategory where it goes.
 */
@Composable
fun PurchaseParts(
    parts: List<PurchasePart>,
    onChange: (List<PurchasePart>) -> Unit,
    categories: List<CategoryDto>,
    rest: Long?,
    restCategory: CategoryDto?,
    checked: Boolean,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    parts.forEachIndexed { index, part ->
        fun change(changed: PurchasePart) = onChange(parts.toMutableList().also { it[index] = changed })
        val missing = categories.none { it.id == part.categoryId }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            SelectField(
                texts.category,
                categories.map<CategoryDto, Pair<String?, String>> { it.id to it.name },
                part.categoryId,
                { change(part.copy(categoryId = it)) },
                "part-$index-category",
                Modifier.weight(1.2f),
                error = texts.errorCategoryMissing.takeIf { checked && missing },
                placeholder = texts.notChosen,
            )
            LabeledField(
                texts.amount,
                part.amount,
                { change(part.copy(amount = it)) },
                "part-$index-amount",
                Modifier.weight(1f),
                placeholder = formats.number(0),
                keyboard = KeyboardType.Decimal,
                error = texts.errorAmount.takeIf { checked && formats.partAmount(part) == null },
            )
            Box(Modifier.padding(top = 32.dp)) {
                RoundButton(Glyph.CLOSE, texts.removePart, "part-$index-remove", {
                    onChange(parts.filterIndexed { other, _ -> other != index })
                })
            }
        }
    }
    if (rest != null) {
        if (rest > 0) {
            Muted(
                texts.restGoesTo(formats.money(rest), restCategory?.name ?: texts.notChosen),
                Modifier.testTag("rest"),
                size = 13.sp,
            )
        } else {
            Text(
                texts.errorTooMuch,
                Modifier.testTag("rest"),
                fontSize = 13.sp,
                color = LocalPalette.current.danger,
            )
        }
    }
    LinkButton(
        if (parts.isEmpty()) texts.split else texts.addPart,
        { onChange(parts + PurchasePart()) },
        "add-part",
    )
}

/** The amount of [part] in cents, if it is one. */
fun Formats.partAmount(part: PurchasePart): Long? = readAmount(part.amount)?.takeIf { it > 0 }
