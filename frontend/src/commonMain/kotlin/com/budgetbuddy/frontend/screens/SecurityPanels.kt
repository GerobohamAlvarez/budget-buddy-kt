package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.api.AccessTokenDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.McpCallDto
import com.budgetbuddy.api.NewTokenRequest
import com.budgetbuddy.api.PasswordRequest
import com.budgetbuddy.api.ProposalDto
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.Badge
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.ConfirmDialog
import com.budgetbuddy.frontend.ui.CopyField
import com.budgetbuddy.frontend.ui.DataTable
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.GlyphIcon
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.SideBySide
import com.budgetbuddy.frontend.ui.TableColumn
import com.budgetbuddy.frontend.ui.Tone
import com.budgetbuddy.frontend.ui.color
import com.budgetbuddy.frontend.ui.rememberSubmission

@Composable
fun PasswordPanel(
    state: AppState,
    modifier: Modifier,
) {
    val texts = LocalTexts.current
    var current by remember { mutableStateOf("") }
    var changed by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)

    fun save() {
        saved = false
        submission.run {
            state.changePassword(PasswordRequest(current, changed))
            current = ""
            changed = ""
            saved = true
        }
    }
    Panel(modifier, texts.changePassword) {
        submission.failure?.let { ErrorBanner(texts.error(it)) }
        SideBySide(
            1f to {
                LabeledField(
                    texts.currentPassword,
                    current,
                    { typed -> current = typed },
                    "current-password",
                    it,
                    password = true,
                )
            },
            1f to {
                LabeledField(
                    texts.newPassword,
                    changed,
                    { typed -> changed = typed },
                    "new-password",
                    it,
                    password = true,
                    onSubmit = ::save,
                )
            },
        )
        Muted(texts.passwordNote, size = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(
                texts.changePassword,
                ::save,
                Modifier.testTag("change-password"),
                enabled = !submission.running && current.isNotEmpty() && changed.isNotEmpty(),
            )
            if (saved) Muted(texts.passwordChanged, Modifier.testTag("password-changed"))
        }
    }
}

private class AssistantsData(
    val tokens: List<AccessTokenDto>,
    val calls: List<McpCallDto>,
    val proposals: List<ProposalDto>,
)

/** The personal tokens for assistants and what they have done with them. */
@Composable
fun AssistantsPanel(state: AppState) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var version by remember { mutableIntStateOf(0) }
    var names by remember { mutableStateOf(emptyList<String>()) }
    var creating by remember { mutableStateOf(false) }
    var revoked by remember { mutableStateOf<AccessTokenDto?>(null) }
    var revokingAll by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val narrow = LocalNarrow.current
    val add: @Composable () -> Unit = {
        SecondaryButton(texts.newToken, { creating = true }, Modifier.testTag("new-token"))
    }
    val listed: @Composable (AssistantsData) -> Unit = { data ->
        if (data.tokens.isEmpty()) Muted(texts.noTokens)
        data.tokens.forEach { token ->
            val issued =
                if (token.issuedOn == state.today) {
                    texts.issuedToday
                } else {
                    texts.issuedDay(formats.day(token.issuedOn, state.today))
                }
            val expires =
                if (token.expiresOn > state.today) {
                    texts.expiresDay(formats.date(token.expiresOn))
                } else {
                    texts.expiredDay(formats.date(token.expiresOn))
                }
            val badge: @Composable () -> Unit = {
                Badge(texts.scope(token.scope), if (token.scope == "read_write") Tone.INFO else Tone.NEUTRAL)
            }
            ListRow(
                token.name,
                if (narrow) "" else "$issued\n$expires",
                Modifier.testTag("token-${token.name}"),
                icon = { Disc(Glyph.CHAT, LocalPalette.current.info) },
                badge = { if (!narrow) badge() },
                below = {
                    if (narrow) {
                        badge()
                        Muted("$issued\n$expires")
                    }
                },
            ) {
                SecondaryButton(
                    texts.revoke,
                    { revoked = token },
                    Modifier
                        .testTag("revoke-${token.name}")
                        .semantics { contentDescription = "${texts.revoke} ${token.name}" },
                    danger = true,
                )
            }
        }
        if (data.tokens.size > 1) {
            SecondaryButton(texts.revokeAll, { revokingAll = true }, Modifier.testTag("revoke-all"), danger = true)
        }
    }
    val load: suspend () -> AssistantsData = {
        coroutineScope {
            val tokens = async { state.api.accessTokens().also { all -> names = all.map { it.name } } }
            val calls = async { state.api.mcpCalls() }
            val proposals = async { state.api.proposals() }
            AssistantsData(tokens.await(), calls.await(), proposals.await())
        }
    }
    if (narrow) {
        Panel(title = texts.assistants, action = add) {
            Muted(texts.assistantsNote)
            AiWarning()
            Loaded(state, version, load = load) { data ->
                ProposalList(state, data.proposals) { version++ }
                listed(data)
                HorizontalDivider(color = LocalPalette.current.track)
                CellText(texts.lastCalls, weight = FontWeight.SemiBold)
                if (data.calls.isEmpty()) Muted(texts.noCalls) else CallList(state, data.calls)
            }
        }
    } else {
        Loaded(state, version, load = load) { data ->
            SideBySide(
                1f to {
                    Panel(it, texts.assistants, add, scrolls = true) {
                        Muted(texts.assistantsNote)
                        AiWarning()
                        listed(data)
                    }
                },
                1f to {
                    Column(it, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (data.proposals.isNotEmpty()) {
                            Panel(Modifier.weight(2f), texts.proposals, scrolls = true) {
                                ProposalList(state, data.proposals) { version++ }
                            }
                        }
                        Panel(Modifier.weight(1f), texts.lastCalls, spacing = 4.dp, scrolls = true) {
                            if (data.calls.isEmpty()) Muted(texts.noCalls) else CallList(state, data.calls)
                        }
                    }
                },
                fills = true,
            )
        }
    }
    if (creating) {
        NewTokenDialog(state, names) {
            creating = false
            version++
        }
    }
    if (revokingAll) {
        ConfirmDialog(
            texts.revokeAll,
            texts.revokeAllQuestion,
            texts.yesRevoke,
            submission,
            { revokingAll = false },
        ) {
            submission.run {
                state.api.revokeAccessTokens()
                revokingAll = false
                version++
            }
        }
    }
    revoked?.let { token ->
        ConfirmDialog(texts.revoke, texts.revokeQuestion(token.name), texts.yesRevoke, submission, { revoked = null }) {
            submission.run {
                state.api.revokeAccessToken(token.id)
                revoked = null
                version++
            }
        }
    }
}

/** What happens with the data once an assistant has them is not in the hands of the app. */
@Composable
private fun AiWarning() {
    Row(Modifier.testTag("ai-warning"), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlyphIcon(Glyph.WARNING, 20.dp, LocalPalette.current.warning)
        Muted(LocalTexts.current.aiWarning, Modifier.weight(1f), size = 13.sp)
    }
}

private fun Texts.scope(scope: String) = scopes.firstOrNull { it.first == scope }?.second ?: scope

private val Texts.scopes: List<Pair<String, String>>
    get() =
        listOf(
            ADVICE to scopeAdvice,
            "read" to scopeRead,
            "propose" to scopePropose,
            "read_write" to scopeWrite,
        )

private fun Texts.scopeNote(scope: String) =
    when (scope) {
        ADVICE -> scopeAdviceNote
        "read" -> scopeReadNote
        "propose" -> scopeProposeNote
        else -> scopeWriteNote
    }

private const val ADVICE = "advice"

@Composable
private fun CallList(
    state: AppState,
    calls: List<McpCallDto>,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    calls.forEach { call ->
        val (day, hour) = state.localTime(call.calledAt).split('T')
        val result = call.errorCode?.let { texts.error(it) } ?: texts.worked
        ListRow(call.tool, "${formats.date(day)} $hour · ${call.tokenName}\n$result", icon = {})
    }
}

/** Issues a token and shows it, only this time. */
@Composable
private fun NewTokenDialog(
    state: AppState,
    used: List<String>,
    onClose: () -> Unit,
) {
    val texts = LocalTexts.current

    // Two with the same name cannot be told apart when one has to be revoked.
    fun freeName(assistant: Assistant) =
        assistant.tokenName.let { name ->
            (listOf(name) + (2..used.size + 2).map { "$name $it" }).first { it !in used }
        }
    var assistant by remember { mutableStateOf(Assistant.CLAUDE_CODE) }
    var name by remember { mutableStateOf(freeName(assistant)) }
    var scope by remember { mutableStateOf("read") }
    var issued by remember { mutableStateOf<String?>(null) }
    val submission = rememberSubmission(state)
    val token = issued
    if (token == null) {
        FormDialog(
            texts.newToken,
            submission,
            onClose,
            { submission.run { issued = state.api.issueAccessToken(NewTokenRequest(name, scope)).token } },
            texts.createToken,
            fieldCodes = setOf(ErrorCodes.INVALID_NAME),
        ) {
            SelectField(
                texts.assistant,
                Assistant.entries.map { it to it.label },
                assistant,
                {
                    if (name == freeName(assistant)) name = freeName(it)
                    // What a small model can manage, and the least it can break if a text tricks it.
                    if (it == Assistant.LM_STUDIO) scope = ADVICE
                    assistant = it
                },
                "token-assistant",
            )
            LabeledField(
                texts.tokenName,
                name,
                { name = it },
                "token-name",
                error = texts.errorInvalidName.takeIf { submission.code == ErrorCodes.INVALID_NAME },
            )
            SelectField(
                texts.scope,
                texts.scopes,
                scope,
                { scope = it },
                "token-scope",
            )
            Muted(texts.scopeNote(scope), size = 13.sp)
            AiWarning()
        }
    } else {
        FormDialog(texts.yourToken, submission, onClose, onClose, texts.done, onlyInforms = true, wide = true) {
            Muted(texts.tokenOnce)
            CopyField(texts.yourToken, token, "issued-token", state::copy)
            Muted(
                when (assistant) {
                    Assistant.CLAUDE_CODE -> texts.connectClaudeCode
                    Assistant.CLAUDE_DESKTOP -> texts.connectClaudeDesktop
                    Assistant.CODEX -> texts.connectCodex
                    Assistant.LM_STUDIO -> texts.connectLmStudio
                },
            )
            CopyField(assistant.label, assistant.setup(state.mcpUrl, token), "issued-command", state::copy)
            if (state.installation != null) Muted(texts.connectOpen)
        }
    }
}
