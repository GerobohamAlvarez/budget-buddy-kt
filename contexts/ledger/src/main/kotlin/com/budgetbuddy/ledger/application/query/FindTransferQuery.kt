package com.budgetbuddy.ledger.application.query

import com.budgetbuddy.ledger.application.port.MovementView
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.UserId

/** Null if the user has no such transfer. */
data class FindTransferQuery(
    val userId: UserId,
    val transferId: TransferId,
) : LedgerQuery<MovementView?>
