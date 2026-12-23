package com.budgetbuddy.ledger.application.command

import com.budgetbuddy.sharedkernel.application.Command

/** Every command of the ledger context. Commands outside this hierarchy fail the completeness test. */
sealed interface LedgerCommand<E> : Command<E>
