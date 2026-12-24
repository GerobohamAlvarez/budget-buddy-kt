package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.AboutUserDto
import com.budgetbuddy.api.FinancialOverviewDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.CheckRow
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.SideBySide
import com.budgetbuddy.frontend.ui.rememberSubmission

private class AboutData(
    val about: AboutUserDto,
    val overview: FinancialOverviewDto?,
)

/** What the user says about their life, next to what their transactions already say. */
@Composable
fun AboutPanels(state: AppState) {
    val load: suspend () -> AboutData = {
        coroutineScope {
            val about = async { state.api.aboutUser() }
            val overview = async { state.api.financialOverview() }
            AboutData(about.await(), overview.await())
        }
    }
    Loaded(state, load = load) { data ->
        SideBySide(
            2f to { AboutPanel(state, data.about, it) },
            1f to { FiguresPanel(data.overview, it) },
        )
    }
}

@Composable
private fun AboutPanel(
    state: AppState,
    about: AboutUserDto,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current

    fun amount(minor: Long?) = minor?.let { formats.number(it) }.orEmpty()
    var people by remember { mutableStateOf(about.people?.toString().orEmpty()) }
    var dependents by remember { mutableStateOf(about.dependents?.toString().orEmpty()) }
    var housing by remember { mutableStateOf(about.housing) }
    var work by remember { mutableStateOf(about.work) }
    var debt by remember { mutableStateOf(amount(about.debtMinor)) }
    var monthly by remember { mutableStateOf(amount(about.debtMonthlyMinor)) }
    var interest by remember { mutableStateOf(amount(about.debtInterest?.toLong())) }
    var cushion by remember { mutableStateOf(about.cushionMonths?.toString().orEmpty()) }
    var note by remember { mutableStateOf(about.note) }
    var shared by remember { mutableStateOf(about.shared) }
    var saved by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)

    fun save() {
        val counts = listOf(people, dependents, cushion).map { it.isBlank() to it.trim().toIntOrNull() }
        val amounts = listOf(debt, monthly, interest).map { it.isBlank() to formats.readAmount(it) }
        saved = false
        // Something typed that cannot be read is not the same as nothing.
        wrong = (counts + amounts).any { (blank, value) -> !blank && value == null }
        if (wrong) return
        submission.run {
            state.api.changeAboutUser(
                AboutUserDto(
                    counts[0].second,
                    counts[1].second,
                    housing,
                    work,
                    amounts[0].second,
                    amounts[1].second,
                    amounts[2].second?.coerceIn(-1, Int.MAX_VALUE.toLong())?.toInt(),
                    counts[2].second,
                    note,
                    shared,
                ),
            )
            saved = true
        }
    }

    @Composable
    fun number(
        label: String,
        value: String,
        tag: String,
        modifier: Modifier,
        onChange: (String) -> Unit,
    ) = LabeledField(
        label,
        value,
        {
            onChange(it)
            saved = false
        },
        tag,
        modifier,
        keyboard = KeyboardType.Decimal,
    )

    Panel(modifier, texts.tabAbout, spacing = 10.dp) {
        Muted(texts.aboutNote, size = 13.sp)
        if (wrong) ErrorBanner(texts.errorAbout)
        submission.failure?.let { ErrorBanner(texts.error(it)) }
        SideBySide(
            1f to { number(texts.peopleAtHome, people, "about-people", it) { typed -> people = typed } },
            1f to { number(texts.dependents, dependents, "about-dependents", it) { typed -> dependents = typed } },
            1f to { number(texts.cushionWanted, cushion, "about-cushion", it) { typed -> cushion = typed } },
        )
        SideBySide(
            1f to {
                val options = listOf(null to texts.notSaid) + texts.housingNames.toList()
                SelectField(texts.housing, options, housing, { chosen -> housing = chosen }, "about-housing", it)
            },
            1f to {
                val options = listOf(null to texts.notSaid) + texts.workNames.toList()
                SelectField(texts.work, options, work, { chosen -> work = chosen }, "about-work", it)
            },
        )
        SideBySide(
            1f to { number(texts.debtTotal, debt, "about-debt", it) { typed -> debt = typed } },
            1f to { number(texts.debtMonthly, monthly, "about-monthly", it) { typed -> monthly = typed } },
            1f to { number(texts.debtInterest, interest, "about-interest", it) { typed -> interest = typed } },
        )
        LabeledField(
            texts.aboutFreeNote,
            note,
            {
                note = it
                saved = false
            },
            "about-note",
            placeholder = texts.aboutFreeHint,
        )
        CheckRow(
            texts.shareAbout,
            shared,
            {
                shared = it
                saved = false
            },
            "about-shared",
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(texts.save, ::save, Modifier.testTag("about-save"), enabled = !submission.running)
            if (saved) {
                Muted(texts.saved, Modifier.testTag("about-saved"))
            } else {
                Muted(texts.shareAboutNote, Modifier.weight(1f), size = 13.sp)
            }
        }
    }
}

@Composable
private fun FiguresPanel(
    overview: FinancialOverviewDto?,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    Panel(modifier, texts.yourFigures) {
        if (overview == null) {
            Muted(texts.noFigures)
            return@Panel
        }
        Muted(texts.averageOf(formats.shortMonth(overview.from), formats.shortMonth(overview.to)), size = 13.sp)
        Figure(texts.usualIncome, formats.money(overview.incomeMinor), "usual-income")
        Figure(texts.usualExpense, formats.money(overview.expenseMinor), "usual-expense")
        val saved = overview.incomeMinor - overview.expenseMinor
        Figure(texts.usualSaving, formats.money(saved, signed = true), "usual-saving")
        Figure(texts.repeatsMonthly, formats.money(overview.repeatedMonthlyMinor), "usual-repeated")
        Figure(texts.availableNow, formats.money(overview.availableMinor), "available")
        overview.cushionTenths?.let {
            val months = formats.decimal("${it / TENTHS}.${it % TENTHS}")
            Figure(texts.cushionNow, texts.monthsLong(months), "cushion")
        }
    }
}

private const val TENTHS = 10

@Composable
private fun Figure(
    label: String,
    value: String,
    tag: String,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Muted(label, Modifier.weight(1f))
        CellText(value, Modifier.testTag(tag), weight = FontWeight.SemiBold)
    }
}
