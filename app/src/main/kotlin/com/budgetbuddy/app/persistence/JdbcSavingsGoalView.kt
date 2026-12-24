package com.budgetbuddy.app.persistence

import java.time.LocalDate

import com.budgetbuddy.budgeting.application.port.GoalCompletion
import com.budgetbuddy.budgeting.application.port.SavingsGoalRecord
import com.budgetbuddy.budgeting.application.port.SavingsGoalView
import com.budgetbuddy.budgeting.events.GoalIcon
import com.budgetbuddy.budgeting.events.SavingsGoalDetails
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.Color
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

class JdbcSavingsGoalView(
    private val database: Database,
) : SavingsGoalView {
    override suspend fun save(
        userId: UserId,
        goal: SavingsGoalRecord,
    ) {
        val details = goal.details
        database.execute(
            """
            INSERT INTO savings_goals
                (goal_id, user_id, name, target_minor, saved_minor, currency, due_on, account_id, icon, color)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (goal_id) DO UPDATE SET name = excluded.name, target_minor = excluded.target_minor,
                saved_minor = excluded.saved_minor, currency = excluded.currency, due_on = excluded.due_on,
                account_id = excluded.account_id, icon = excluded.icon, color = excluded.color
            """,
            goal.savingsGoalId.value,
            userId.value,
            details.name,
            details.target.amountMinor,
            details.saved.amountMinor,
            details.target.currency.name,
            details.dueOn,
            details.accountId?.value,
            details.icon?.name,
            details.color?.hex,
        )
    }

    override suspend fun complete(
        savingsGoalId: SavingsGoalId,
        completion: GoalCompletion?,
    ) {
        database.execute(
            "UPDATE savings_goals SET completed_on = ?, completed_saved_minor = ? WHERE goal_id = ?",
            completion?.completedOn,
            completion?.saved?.amountMinor,
            savingsGoalId.value,
        )
    }

    override suspend fun remove(savingsGoalId: SavingsGoalId) {
        database.execute("DELETE FROM savings_goals WHERE goal_id = ?", savingsGoalId.value)
    }

    override suspend fun clear() {
        database.execute("TRUNCATE savings_goals")
    }

    override suspend fun goals(userId: UserId): List<SavingsGoalRecord> =
        database.query(
            "SELECT * FROM savings_goals WHERE user_id = ? ORDER BY due_on, name, goal_id",
            userId.value,
        ) { row ->
            val currency = Currency.valueOf(row.getString("currency"))
            SavingsGoalRecord(
                SavingsGoalId(row.getString("goal_id")),
                SavingsGoalDetails(
                    row.getString("name"),
                    Money(row.getLong("target_minor"), currency),
                    row.getObject("due_on", LocalDate::class.java),
                    Money(row.getLong("saved_minor"), currency),
                    row.getString("account_id")?.let(::AccountId),
                    row.getString("icon")?.let(GoalIcon::valueOf),
                    row.getString("color")?.let(::Color),
                ),
                row.getObject("completed_on", LocalDate::class.java)?.let {
                    GoalCompletion(it, Money(row.getLong("completed_saved_minor"), currency))
                },
            )
        }
}
