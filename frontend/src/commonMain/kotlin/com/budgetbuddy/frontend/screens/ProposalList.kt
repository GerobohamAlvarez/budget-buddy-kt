package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

import com.budgetbuddy.api.ProposalDetailDto
import com.budgetbuddy.api.ProposalDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.Formats
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.LinkButton
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.rememberSubmission

private const val SHOWN_MOVEMENTS = 5

/** What assistants want to change, with all that would change, and the buttons to decide. */
@Composable
fun ProposalList(
    state: AppState,
    proposals: List<ProposalDto>,
    onChange: () -> Unit,
) {
    if (proposals.isEmpty()) return
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val submission = rememberSubmission(state)

    fun decide(
        done: String,
        call: suspend () -> Unit,
    ) = submission.run(Notice(done)) {
        call()
        onChange()
    }
    Muted(texts.proposalsNote)
    submission.failure?.let { ErrorBanner(texts.error(it)) }
    proposals.forEach { proposal ->
        Column(
            Modifier.fillMaxWidth().testTag("proposal-${proposal.id}"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CellText(texts.toolNames[proposal.tool] ?: proposal.tool, weight = FontWeight.SemiBold)
            Muted(
                texts.proposedBy(
                    proposal.tokenName,
                    formats.date(state.localTime(proposal.proposedAt).substringBefore('T')),
                ),
            )
            proposal.details.forEach {
                CellText("${texts.argumentNames[it.name] ?: it.name}: ${texts.valueOf(it, formats)}")
            }
            var all by remember(proposal.id) { mutableStateOf(proposal.movements.size <= SHOWN_MOVEMENTS) }
            proposal.movements.take(if (all) Int.MAX_VALUE else SHOWN_MOVEMENTS).forEach {
                val place = listOfNotNull(it.category?.name, formats.money(it.amountMinor)).joinToString(" · ")
                Muted("${formats.date(it.date)} · ${it.description} · $place")
            }
            // Nobody should approve what they cannot see.
            if (!all) LinkButton(texts.seeAllOf(proposal.movements.size), { all = true }, "all-of-${proposal.id}")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    texts.discard,
                    { decide(texts.proposalDiscarded) { state.api.discardProposal(proposal.id) } },
                    Modifier.weight(1f).testTag("discard-${proposal.id}"),
                    enabled = !submission.running,
                )
                PrimaryButton(
                    texts.approve,
                    { decide(texts.proposalApproved) { state.api.approveProposal(proposal.id) } },
                    Modifier.weight(1f).testTag("approve-${proposal.id}"),
                    enabled = !submission.running,
                )
            }
        }
        HorizontalDivider(color = LocalPalette.current.track)
    }
}

private fun Texts.valueOf(
    detail: ProposalDetailDto,
    formats: Formats,
): String =
    when (detail.name) {
        "housing" -> {
            housingNames[detail.value]
        }

        "work" -> {
            workNames[detail.value]
        }

        "kind", "to", "applyToExisting" -> {
            valueNames[detail.value]
        }

        else -> {
            detail.value
                .toLongOrNull()
                ?.takeIf { detail.name.endsWith("Minor") }
                ?.let { formats.money(it) }
        }
    } ?: detail.value
