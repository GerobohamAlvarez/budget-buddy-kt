package com.budgetbuddy.ledger.application.command

import com.budgetbuddy.ledger.domain.aggregate.AccountError
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

/** Corrects what an account had before its first transaction. */
data class ChangeOpeningBalanceCommand(
    val accountId: AccountId,
    val userId: UserId,
    val openingBalance: Money,
) : LedgerCommand<AccountError>
