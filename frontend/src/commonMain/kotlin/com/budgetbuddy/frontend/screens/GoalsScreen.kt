package com.budgetbuddy.frontend.screens

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.client.request.delete
import io.ktor.client.request.request

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.SavingsGoalDto
import com.budgetbuddy.api.SavingsGoalRequest
import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Notice
import com.budgetbuddy.frontend.i18n.LocalFormats
import com.budgetbuddy.frontend.i18n.LocalTexts
import com.budgetbuddy.frontend.i18n.error
import com.budgetbuddy.frontend.theme.CATEGORY_COLORS
import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.categoryColor
import com.budgetbuddy.frontend.ui.CardGrid
import com.budgetbuddy.frontend.ui.CellText
import com.budgetbuddy.frontend.ui.ColorPicker
import com.budgetbuddy.frontend.ui.DateField
import com.budgetbuddy.frontend.ui.Disc
import com.budgetbuddy.frontend.ui.EmptyState
import com.budgetbuddy.frontend.ui.ErrorBanner
import com.budgetbuddy.frontend.ui.FormDialog
import com.budgetbuddy.frontend.ui.Glyph
import com.budgetbuddy.frontend.ui.Heading
import com.budgetbuddy.frontend.ui.IconPicker
import com.budgetbuddy.frontend.ui.LabeledField
import com.budgetbuddy.frontend.ui.ListRow
import com.budgetbuddy.frontend.ui.Loaded
import com.budgetbuddy.frontend.ui.LocalNarrow
import com.budgetbuddy.frontend.ui.Muted
import com.budgetbuddy.frontend.ui.NewButton
import com.budgetbuddy.frontend.ui.PageHeader
import com.budgetbuddy.frontend.ui.Panel
import com.budgetbuddy.frontend.ui.PrimaryButton
import com.budgetbuddy.frontend.ui.ScrollArea
import com.budgetbuddy.frontend.ui.SecondaryButton
import com.budgetbuddy.frontend.ui.SelectField
import com.budgetbuddy.frontend.ui.ShareBar
import com.budgetbuddy.frontend.ui.Submission
import com.budgetbuddy.frontend.ui.Tone
import com.budgetbuddy.frontend.ui.TwoColumns
import com.budgetbuddy.frontend.ui.color
import com.budgetbuddy.frontend.ui.fillsPage
import com.budgetbuddy.frontend.ui.rememberSubmission

private const val CARDS_PER_ROW = 3

private class GoalsData(
    val goals: List<SavingsGoalDto>,
    val accounts: List<AccountDto>,
)

/** What the user wants to save, and how much a month it takes. */
@Composable
fun GoalsScreen(state: AppState) {
    val texts = LocalTexts.current
    var version by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    var edited by remember { mutableStateOf<SavingsGoalDto?>(null) }

    fun close(changed: Boolean) {
        creating = false
        edited = null
        if (changed) version++
    }
    PageHeader(texts.goals, texts.goalsSubtitle) {
        NewButton(texts.newGoal, texts.newGoalShort, "new-goal") { creating = true }
    }
    Loaded(
        state,
        version,
        load = {
            coroutineScope {
                val goals = async { state.api.savingsGoals() }
                val accounts = async { state.api.accounts() }
                GoalsData(goals.await(), accounts.await())
            }
        },
    ) { data ->
        if (data.goals.isEmpty()) {
            Panel { EmptyState(texts.noGoals, texts.noGoalsNote) }
        } else {
            val (completed, open) = data.goals.partition { it.completedOn != null }
            val submission = rememberSubmission(state)
            submission.failure?.let { ErrorBanner(texts.error(it)) }
            val monthly = data.goals.sumOf { it.monthlyMinor }
            if (open.size > 1 && monthly > 0) {
                Panel(spacing = 2.dp) {
                    Muted(texts.goalNeedMonthly)
                    Heading(LocalFormats.current.money(monthly), Modifier.testTag("goals-monthly"), size = 28.sp)
                }
            }
            val cards: @Composable () -> Unit = {
                CardGrid(open, CARDS_PER_ROW) { goal, card ->
                    val account = data.accounts.firstOrNull { it.id == goal.accountId }
                    GoalCard(goal, account, submission, { edited = goal }, card) {
                        // It is undone from the notice, when this screen may be another one.
                        val undo: suspend () -> Unit = { state.api.reopenSavingsGoal(goal.id) }
                        submission.run(Notice(texts.goalCompleted, undo)) {
                            state.api.completeSavingsGoal(goal.id)
                            version++
                        }
                    }
                }
                if (completed.isNotEmpty()) {
                    CompletedGoals(completed, submission) { goal ->
                        submission.run(Notice(texts.goalReopened)) {
                            state.api.reopenSavingsGoal(goal.id)
                            version++
                        }
                    }
                }
            }
            if (LocalNarrow.current) cards() else ScrollArea(Modifier.fillsPage(), 16.dp) { cards() }
        }
        if (creating) GoalDialog(state, null, data.accounts, ::close)
        edited?.let { GoalDialog(state, it, data.accounts, ::close) }
    }
}

@Composable
private fun GoalCard(
    goal: SavingsGoalDto,
    account: AccountDto?,
    submission: Submission,
    onEdit: () -> Unit,
    modifier: Modifier,
    onComplete: () -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    val tone =
        when (goal.status) {
            "reached" -> Tone.GOOD
            "overdue" -> Tone.WARNING
            else -> Tone.INFO
        }
    val due = texts.goalUntil(texts.inSentence(formats.month(goal.dueOn.take(7))))
    Panel(modifier.testTag("goal-${goal.name}"), spacing = 10.dp) {
        ListRow(goal.name, listOfNotNull(due, account?.name).joinToString(" · "), icon = { GoalDisc(goal) }) {
            SecondaryButton(
                texts.edit,
                onEdit,
                Modifier.testTag("edit-${goal.name}").semantics { contentDescription = "${texts.edit} ${goal.name}" },
            )
        }
        Column {
            Heading(formats.money(goal.savedMinor), size = 26.sp)
            Muted("${texts.ofLimit(formats.money(goal.targetMinor))} · ${texts.percent(goal.percentage)}")
        }
        ShareBar(
            goal.percentage / 100f,
            categoryColor(goal.color, LocalPalette.current),
            Modifier.semantics { contentDescription = "${goal.name}: ${texts.percent(goal.percentage)}" },
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CellText(
                when (goal.status) {
                    "reached" -> texts.goalReached
                    "overdue" -> texts.goalOverdue(formats.money(goal.targetMinor - goal.savedMinor))
                    else -> texts.goalMonthly(formats.money(goal.monthlyMinor))
                },
                Modifier.weight(1f).testTag("plan-${goal.name}"),
                color = if (tone == Tone.INFO) LocalPalette.current.text else tone.color(),
                weight = FontWeight.SemiBold,
            )
            val tagged =
                Modifier
                    .testTag("complete-${goal.name}")
                    .semantics { contentDescription = "${texts.completeGoal} ${goal.name}" }
            if (goal.status == "reached") {
                PrimaryButton(texts.completeGoal, onComplete, tagged, !submission.running)
            } else {
                SecondaryButton(texts.completeGoal, onComplete, tagged, !submission.running)
            }
        }
    }
}

@Composable
private fun GoalDisc(goal: SavingsGoalDto) =
    Disc(Glyph.ofGoals[goal.icon] ?: Glyph.FLAG, categoryColor(goal.color, LocalPalette.current))

/** What the user is done with: it asks for no more savings, and keeps what there was that day. */
@Composable
private fun CompletedGoals(
    goals: List<SavingsGoalDto>,
    submission: Submission,
    onReopen: (SavingsGoalDto) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    Panel(title = texts.completedGoals, spacing = 4.dp) {
        goals.sortedByDescending { it.completedOn }.forEach { goal ->
            ListRow(
                goal.name,
                texts.goalCompletedOn(
                    formats.shortDay(goal.completedOn.orEmpty()),
                    formats.money(goal.savedMinor),
                    formats.money(goal.targetMinor),
                ),
                Modifier.testTag("completed-${goal.name}"),
                icon = { GoalDisc(goal) },
            ) {
                SecondaryButton(
                    texts.reopenGoal,
                    { onReopen(goal) },
                    Modifier
                        .testTag("reopen-${goal.name}")
                        .semantics { contentDescription = "${texts.reopenGoal} ${goal.name}" },
                    !submission.running,
                )
            }
        }
    }
}

/** Creates a goal, or changes or deletes [goal]. */
@Composable
private fun GoalDialog(
    state: AppState,
    goal: SavingsGoalDto?,
    accounts: List<AccountDto>,
    onClose: (changed: Boolean) -> Unit,
) {
    val texts = LocalTexts.current
    val formats = LocalFormats.current
    var name by remember { mutableStateOf(goal?.name.orEmpty()) }
    var target by remember { mutableStateOf(goal?.let { formats.number(it.targetMinor) }.orEmpty()) }
    var due by remember { mutableStateOf(goal?.let { formats.date(it.dueOn) }.orEmpty()) }
    var accountId by remember { mutableStateOf(goal?.accountId) }
    var saved by remember {
        mutableStateOf(
            goal
                ?.takeIf { it.accountId == null && it.savedMinor > 0 }
                ?.savedMinor
                ?.let(formats::number)
                .orEmpty(),
        )
    }
    var icon by remember { mutableStateOf(goal?.icon ?: "flag") }
    var color by remember { mutableStateOf(goal?.color ?: CATEGORY_COLORS.first()) }
    val shownColor = categoryColor(color, LocalPalette.current)
    var checked by remember { mutableStateOf(false) }
    val submission = rememberSubmission(state)
    val targetMinor = formats.readAmount(target)?.takeIf { it > 0 }
    val dueOn = formats.readDate(due)
    val savedMinor = if (saved.isBlank() || accountId != null) 0 else formats.readAmount(saved)?.takeIf { it >= 0 }

    fun submit() {
        checked = true
        if (name.isBlank() || targetMinor == null || dueOn == null || savedMinor == null) return
        val request = SavingsGoalRequest(name, targetMinor, dueOn, savedMinor, accountId, icon, color)
        submission.run(Notice(texts.saved)) {
            if (goal == null) state.api.createSavingsGoal(request) else state.api.changeSavingsGoal(goal.id, request)
            onClose(true)
        }
    }

    fun delete(deleted: SavingsGoalDto) {
        val kept = if (deleted.accountId == null) deleted.savedMinor else 0
        val same =
            SavingsGoalRequest(
                deleted.name,
                deleted.targetMinor,
                deleted.dueOn,
                kept,
                deleted.accountId,
                deleted.icon,
                deleted.color,
            )
        // A goal whose day has passed cannot be created again.
        val undo: (suspend () -> Unit)? =
            if (deleted.dueOn < state.today) null else ({ state.api.createSavingsGoal(same) })
        submission.run(Notice(texts.goalDeleted, undo)) {
            state.api.deleteSavingsGoal(deleted.id)
            onClose(true)
        }
    }
    FormDialog(
        if (goal == null) texts.newGoal else texts.editGoal,
        submission,
        { onClose(false) },
        ::submit,
        fieldCodes = setOf(ErrorCodes.INVALID_NAME, ErrorCodes.PAST_DATE),
        onDelete = goal?.let { { delete(it) } },
        wide = true,
    ) {
        val figures: @Composable ColumnScope.() -> Unit = {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Disc(Glyph.ofGoals[icon] ?: Glyph.FLAG, shownColor, 56.dp)
                LabeledField(
                    texts.goalName,
                    name,
                    { name = it },
                    "goal-name",
                    startsFocused = goal == null,
                    error =
                        texts.required.takeIf { checked && name.isBlank() }
                            ?: texts.errorInvalidName.takeIf { submission.code == ErrorCodes.INVALID_NAME },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LabeledField(
                    texts.goalTarget,
                    target,
                    { target = it },
                    "goal-target",
                    Modifier.weight(1f),
                    placeholder = formats.number(0),
                    keyboard = KeyboardType.Decimal,
                    error = texts.errorAmount.takeIf { checked && targetMinor == null },
                )
                DateField(
                    state,
                    texts.goalDue,
                    due,
                    { due = it },
                    "goal-due",
                    Modifier.weight(1f),
                    error =
                        texts.errorDate(formats.date(state.today)).takeIf { checked && dueOn == null }
                            ?: texts.errorPastDate.takeIf { submission.code == ErrorCodes.PAST_DATE },
                )
            }
            val usable = accounts.filter { !it.archived || it.id == accountId }
            SelectField(
                texts.goalSource,
                listOf<Pair<String?, String>>(null to texts.goalByHand) + usable.map { it.id to it.name },
                accountId,
                { accountId = it },
                "goal-account",
            )
            if (accountId == null) {
                LabeledField(
                    texts.goalSaved,
                    saved,
                    { saved = it },
                    "goal-saved",
                    placeholder = formats.number(0),
                    keyboard = KeyboardType.Decimal,
                    error = texts.errorAmount.takeIf { checked && savedMinor == null },
                    onSubmit = ::submit,
                )
            } else {
                Muted(texts.goalAccountNote, size = 13.sp)
            }
        }
        TwoColumns(figures) {
            ColorPicker(texts.color, (CATEGORY_COLORS + color).distinct(), color) { color = it }
            IconPicker(texts.icon, texts.iconNames, icon, shownColor, Glyph.ofGoals) { icon = it }
        }
    }
}
