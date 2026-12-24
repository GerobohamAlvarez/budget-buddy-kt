package com.budgetbuddy.frontend.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.BackupKind
import com.budgetbuddy.frontend.Installation
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.Texts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.ui.ConfirmDialog
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.SideBySide
import com.budgetbuddy.frontend.ui.rememberSubmission

private const val SHOWN = 5

/** The backups of the installed app: where they go, making one and going back to one. */
@Composable
fun BackupsPanel(
    state: AppState,
    installation: Installation,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val submission = rememberSubmission(state)
    var version by remember { mutableIntStateOf(0) }
    val phone = LocalNarrow.current
    // On a computer the list scrolls in its panel.
    var all by remember { mutableStateOf(!phone) }
    var restoring by remember { mutableStateOf<Restoring?>(null) }

    fun moment(takenAt: String) = takenAt.split('T').let { (day, hour) -> "${formats.date(day)} $hour" }
    val list: @Composable () -> Unit = {
        Loaded(state, version, load = { installation.backups() }) { list ->
            if (!list.reachable && list.backups.isEmpty()) {
                Muted(texts.noBackups)
            } else if (!list.reachable) {
                ErrorBanner(texts.backupFolderMissing)
            }
            Muted(texts.backupFolder(list.folder), Modifier.testTag("backup-folder"))
            list.backups.take(if (all) list.backups.size else SHOWN).forEach { backup ->
                ListRow(
                    moment(backup.takenAt),
                    texts.backupKind(backup.kind),
                    Modifier.testTag("backup-${backup.takenAt}"),
                    icon = { Disc(Glyph.ARCHIVE, LocalPalette.current.info) },
                ) {
                    SecondaryButton(
                        texts.restore,
                        { restoring = Restoring(backup.path, moment(backup.takenAt)) },
                        Modifier.testTag("restore-${backup.takenAt}"),
                        !submission.running,
                    )
                }
            }
            if (!all && list.backups.size > SHOWN) SecondaryButton(texts.allBackups(list.backups.size), { all = true })
        }
    }
    val actions: @Composable () -> Unit = {
        Muted(texts.backupsNote)
        submission.failure?.let { ErrorBanner(texts.error(it)) }
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PrimaryButton(
                texts.backUpNow,
                {
                    submission.run(Notice(texts.backedUp)) {
                        installation.backUp()
                        version++
                    }
                },
                Modifier.testTag("backup-now"),
                !submission.running,
            )
            SecondaryButton(
                texts.changeFolder,
                { submission.run { if (installation.chooseFolder()) version++ } },
                Modifier.testTag("backup-choose-folder"),
                !submission.running,
            )
            RestoreFileButton(state, installation)
        }
        StartChoice(state, installation)
        Muted(texts.installedVersion(installation.version))
    }
    if (phone) {
        Panel(title = texts.backups) {
            list()
            actions()
        }
    } else {
        SideBySide(
            1f to { Panel(it, texts.backups, scrolls = true) { list() } },
            1f to { Panel(it, texts.tabOptions, scrolls = true) { actions() } },
            fills = true,
        )
    }
    restoring?.let { RestoreDialog(state, installation, it) { restoring = null } }
}

@Composable
private fun StartChoice(
    state: AppState,
    installation: Installation,
) {
    val texts = LocalTexts.current
    val submission = rememberSubmission(state)
    var on by remember { mutableStateOf(installation.startsWithComputer) }
    on?.let { current ->
        submission.failure?.let { ErrorBanner(texts.error(it)) }
        SelectField(
            texts.startWithComputer,
            listOf(false to texts.no, true to texts.yesHidden),
            current,
            { choice ->
                submission.run {
                    installation.startWithComputer(choice)
                    on = choice
                }
            },
            "start-with-computer",
        )
    }
}

/** Restores a backup from anywhere, as in a new computer. */
@Composable
fun RestoreFileButton(
    state: AppState,
    installation: Installation,
    modifier: Modifier = Modifier,
) {
    val texts = LocalTexts.current
    val submission = rememberSubmission(state)
    var chosen by remember { mutableStateOf<Restoring?>(null) }
    SecondaryButton(
        texts.restoreFile,
        {
            submission.run {
                chosen = installation.pickBackup()?.let { Restoring(it, it.substringAfterLast('\\')) }
            }
        },
        modifier.testTag("restore-file"),
        !submission.running,
    )
    chosen?.let { RestoreDialog(state, installation, it) { chosen = null } }
}

private class Restoring(
    val path: String,
    val name: String,
)

@Composable
private fun RestoreDialog(
    state: AppState,
    installation: Installation,
    backup: Restoring,
    onClose: () -> Unit,
) {
    val texts = LocalTexts.current
    val submission = rememberSubmission(state)
    ConfirmDialog(texts.restore, texts.restoreQuestion(backup.name), texts.yesRestore, submission, onClose) {
        submission.run {
            installation.restore(backup.path)
            onClose()
            state.endRestored()
        }
    }
}

private fun Texts.backupKind(kind: BackupKind) =
    when (kind) {
        BackupKind.DAILY -> backupDaily
        BackupKind.MANUAL -> backupManual
        BackupKind.BEFORE_UPDATE -> backupBeforeUpdate
        BackupKind.BEFORE_RESTORE -> backupBeforeRestore
    }
