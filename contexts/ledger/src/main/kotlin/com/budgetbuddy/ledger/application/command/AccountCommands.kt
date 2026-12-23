package com.budgetbuddy.ledger.application.command

import java.time.LocalDate

import com.budgetbuddy.ledger.domain.aggregate.AccountError
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

data class OpenAccountCommand(
    val accountId: AccountId,
    val userId: UserId,
    val name: String,
    val type: AccountType,
    val openingBalance: Money,
    val openedOn: LocalDate,
) : LedgerCommand<AccountError>

data class RenameAccountCommand(
    val accountId: AccountId,
    val userId: UserId,
    val name: String,
) : LedgerCommand<AccountError>

data class ArchiveAccountCommand(
    val accountId: AccountId,
    val userId: UserId,
) : LedgerCommand<AccountError>

data class RestoreAccountCommand(
    val accountId: AccountId,
    val userId: UserId,
) : LedgerCommand<AccountError>
