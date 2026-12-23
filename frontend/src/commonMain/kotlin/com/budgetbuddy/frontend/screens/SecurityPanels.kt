package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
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
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.Badge
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.ConfirmDialog
import com.budgetbuddy.frontend.ui.DataTable
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.FieldShape
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.LinkButton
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
)

/** The personal tokens for assistants and what they have done with them. */
@Composable
fun AssistantsPanel(state: AppState) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var version by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    var revoked by remember { mutableStateOf<AccessTokenDto?>(null) }
    val submission = rememberSubmission(state)
    val narrow = LocalNarrow.current
    Panel(
        title = texts.assistants,
        action = { SecondaryButton(texts.newToken, { creating = true }, Modifier.testTag("new-token")) },
    ) {
        Muted(texts.assistantsNote)
        Loaded(
            state,
            version,
            load = {
                coroutineScope {
                    val tokens = async { state.api.accessTokens() }
                    val calls = async { state.api.mcpCalls() }
                    AssistantsData(tokens.await(), calls.await())
                }
            },
        ) { data ->
            if (data.tokens.isEmpty()) Muted(texts.noTokens)
            data.tokens.forEach { token ->
                val issued = texts.issuedDay(formats.day(token.issuedOn, state.today))
                val badge: @Composable () -> Unit = {
                    Badge(texts.scope(token.scope), if (token.scope == "read") Tone.NEUTRAL else Tone.INFO)
                }
                ListRow(
                    token.name,
                    if (narrow) "" else issued,
                    Modifier.testTag("token-${token.name}"),
                    icon = { Disc(Glyph.CHAT, LocalPalette.current.info) },
                    badge = { if (!narrow) badge() },
                    below = {
                        if (narrow) {
                            badge()
                            Muted(issued)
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
            HorizontalDivider(color = LocalPalette.current.track)
            CellText(texts.lastCalls, weight = FontWeight.SemiBold)
            if (data.calls.isEmpty()) Muted(texts.noCalls) else CallTable(data.calls)
        }
    }
    if (creating) {
        NewTokenDialog(state) {
            creating = false
            version++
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

private fun Texts.scope(scope: String) = if (scope == "read") scopeRead else scopeWrite

@Composable
private fun CallTable(calls: List<McpCallDto>) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val time: (McpCallDto) -> String = { "${formats.date(it.calledAt.take(10))} ${it.calledAt.substring(11, 16)}" }
    val result: (McpCallDto) -> String = { call -> call.errorCode?.let { texts.error(it) } ?: texts.worked }
    if (LocalNarrow.current) {
        calls.forEach { ListRow(it.tool, "${time(it)} · ${it.tokenName}\n${result(it)}", icon = {}) }
        return
    }
    val columns =
        listOf(
            TableColumn(texts.whenCalled, 1.4f),
            TableColumn(texts.tokenName, 1.4f),
            TableColumn(texts.tool, 2f),
            TableColumn(texts.result, 1.4f),
        )
    DataTable(columns, calls, { "call-${it.calledAt}" }) { call, column ->
        when (column) {
            0 -> CellText(time(call))
            1 -> CellText(call.tokenName)
            2 -> CellText(call.tool)
            else -> CellText(result(call))
        }
    }
}

/** Issues a token and shows it, only this time. */
@Composable
private fun NewTokenDialog(
    state: AppState,
    onClose: () -> Unit,
) {
    val texts = LocalTexts.current
    val palette = LocalPalette.current
    var name by remember { mutableStateOf("Claude") }
    var scope by remember { mutableStateOf("read") }
    var issued by remember { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }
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
            LabeledField(
                texts.tokenName,
                name,
                { name = it },
                "token-name",
                error = texts.errorInvalidName.takeIf { submission.code == ErrorCodes.INVALID_NAME },
            )
            SelectField(
                texts.scope,
                listOf("read" to texts.scopeRead, "read_write" to texts.scopeWrite),
                scope,
                { scope = it },
                "token-scope",
            )
        }
    } else {
        FormDialog(texts.yourToken, submission, onClose, onClose, texts.done) {
            val command =
                "claude mcp add --transport http budget-buddy http://localhost:8080/mcp " +
                    "--header \"Authorization: Bearer $token\""
            for ((text, tag) in listOf(token to "token", null to "", command to "command")) {
                if (text == null) {
                    Muted(texts.tokenOnce)
                } else {
                    SelectionContainer {
                        Text(
                            text,
                            Modifier
                                .fillMaxWidth()
                                .background(palette.control, FieldShape)
                                .padding(12.dp)
                                .testTag("issued-$tag"),
                            color = palette.text,
                            fontSize = 14.sp,
                        )
                    }
                }
            }
            LinkButton(
                if (copied) texts.copied else texts.copy,
                {
                    state.copy(token)
                    copied = true
                },
                "copy-token",
            )
        }
    }
}
