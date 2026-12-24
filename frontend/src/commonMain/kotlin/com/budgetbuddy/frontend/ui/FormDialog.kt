package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.ktor.client.call.body
import io.ktor.client.request.delete

import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette

/**
 * Form over the page. Esc closes it and Ctrl + Enter submits it.
 *
 * @param fieldCodes errors that [content] shows next to their fields; any other one goes on top.
 * @param asks it is only a question: it stays small on a phone.
 * @param onlyInforms there is nothing to cancel: only the button that closes it.
 * @param wide with room for two columns on a computer.
 * @param onDelete if there is one, the form has a button with [deleteText].
 */
@Composable
fun FormDialog(
    title: String,
    submission: Submission,
    onClose: () -> Unit,
    onSubmit: () -> Unit,
    submitText: String = LocalTexts.current.save,
    fieldCodes: Set<String> = emptySet(),
    onDelete: (() -> Unit)? = null,
    deleteText: String = LocalTexts.current.delete,
    danger: Boolean = false,
    asks: Boolean = danger,
    onlyInforms: Boolean = false,
    wide: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val texts = LocalTexts.current
    // On a phone a form is a page; a question stays small.
    val fills = LocalNarrow.current && !asks
    val body: @Composable ColumnScope.() -> Unit = {
        submission.failure?.takeIf { submission.code !in fieldCodes }?.let { ErrorBanner(texts.error(it)) }
        content()
    }
    val submitButton: @Composable (Modifier) -> Unit = {
        PrimaryButton(submitText, onSubmit, it.testTag("dialog-submit"), !submission.running, danger)
    }
    Dialog(onClose, DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false)) {
        val keys =
            Modifier
                .semantics { contentDescription = title }
                .onPreviewKeyEvent {
                    val submits = it.key == Key.Enter && (it.isCtrlPressed || it.isMetaPressed)
                    if (submits && it.type == KeyEventType.KeyDown) onSubmit()
                    submits
                }
        if (fills) {
            Column(
                keys
                    .fillMaxSize()
                    .background(LocalPalette.current.background)
                    .wrapContentWidth()
                    .widthIn(max = COLUMN_WIDTH)
                    .padding(16.dp),
            ) {
                Row(
                    Modifier.padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RoundButton(Glyph.BACK, texts.cancel, "dialog-cancel", onClose, background = Color.Transparent)
                    Heading(title, size = 24.sp)
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    content = body,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    submitButton(Modifier.fillMaxWidth())
                    onDelete?.let {
                        SecondaryButton(
                            deleteText,
                            it,
                            Modifier.fillMaxWidth().testTag("dialog-delete"),
                            danger = true,
                        )
                    }
                }
            }
        } else {
            Column(
                Modifier
                    .padding(24.dp)
                    .widthIn(max = if (wide) 900.dp else 540.dp)
                    .fillMaxWidth()
                    .background(LocalPalette.current.surface, PillShape)
                    .then(keys)
                    .padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Heading(title, size = 24.sp)
                // The title and the buttons are always in sight.
                ScrollArea(Modifier.weight(1f, fill = false), 16.dp, "dialog-body", body)
                if (!asks && !onlyInforms) Muted(texts.dialogKeys, size = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    onDelete?.let { SecondaryButton(deleteText, it, Modifier.testTag("dialog-delete"), danger = true) }
                    Spacer(Modifier.weight(1f))
                    if (!onlyInforms) {
                        SecondaryButton(texts.cancel, onClose, Modifier.testTag("dialog-cancel"))
                    }
                    submitButton(Modifier)
                }
            }
        }
    }
}

/** Asks before doing something that cannot be undone. */
@Composable
fun ConfirmDialog(
    title: String,
    question: String,
    confirmText: String,
    submission: Submission,
    onClose: () -> Unit,
    onConfirm: () -> Unit,
) = FormDialog(title, submission, onClose, onConfirm, confirmText, danger = true) { Muted(question) }
