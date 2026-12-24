package com.budgetbuddy.ledger.application.query

import java.time.LocalDate

import com.budgetbuddy.ledger.application.port.AccountView
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.port.MovementFilter
import com.budgetbuddy.ledger.application.port.MovementPage
import com.budgetbuddy.ledger.application.port.MovementView
import com.budgetbuddy.ledger.application.port.RecurrenceRecord
import com.budgetbuddy.ledger.application.port.RuleRecord
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.UserId

data class ListAccountsQuery(
    val userId: UserId,
) : LedgerQuery<List<AccountView>>

data class ListCategoriesQuery(
    val userId: UserId,
    val kind: TransactionKind? = null,
) : LedgerQuery<List<CategoryView>>

/** One page of transactions and transfers, newest first. */
data class ListMovementsQuery(
    val userId: UserId,
    val filter: MovementFilter = MovementFilter(),
    val limit: Int = 50,
    val offset: Int = 0,
) : LedgerQuery<MovementPage>

/** Every movement that [filter] accepts, newest first. */
data class ExportMovementsQuery(
    val userId: UserId,
    val filter: MovementFilter,
) : LedgerQuery<List<MovementView>>

/** Null if the user has no such transaction. */
data class FindTransactionQuery(
    val userId: UserId,
    val transactionId: TransactionId,
) : LedgerQuery<MovementView?>

/** How many transactions each category has; those without any are left out. */
data class CountTransactionsQuery(
    val userId: UserId,
) : LedgerQuery<Map<CategoryId, Int>>

data class ListRecurrencesQuery(
    val userId: UserId,
) : LedgerQuery<List<RecurrenceRecord>>

/** Of every user: only for the daily job. */
data object UsersWithDueOccurrencesQuery : LedgerQuery<List<UserId>>

data class ListRulesQuery(
    val userId: UserId,
) : LedgerQuery<List<RuleRecord>>

/** One line of a bank statement: [signedMinor] is negative if it is an expense. */
data class StatementRow(
    val date: LocalDate,
    val signedMinor: Long,
    val description: String,
)

/**
 * @property isDuplicated the account already has it.
 * @property rule the one that fits, if any.
 * @property occurrence which one it is, from 1, of the equal rows of the statement.
 * @property similarOn day of a movement of the same amount, a few days away, that may be this one.
 */
data class ReviewedRow(
    val isDuplicated: Boolean,
    val rule: RuleRecord?,
    val occurrence: Int = 1,
    val similarOn: LocalDate? = null,
)

/** Reviews a statement before importing it; one result for each row, in order. Null if the account is not of the user. */
data class ReviewStatementQuery(
    val userId: UserId,
    val accountId: AccountId,
    val rows: List<StatementRow>,
) : LedgerQuery<List<ReviewedRow>?>

/**
 * How many stored transactions a rule fits that have another category. Those that a more precise rule fits,
 * and those of archived accounts, are left out.
 */
data class CountRuleMatchesQuery(
    val userId: UserId,
    val ruleId: CategorizationRuleId,
) : LedgerQuery<Int>
