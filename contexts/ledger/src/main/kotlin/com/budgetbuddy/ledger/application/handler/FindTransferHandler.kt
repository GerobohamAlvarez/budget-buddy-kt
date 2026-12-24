package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.MovementView
import com.budgetbuddy.ledger.application.query.FindTransferQuery
import com.budgetbuddy.sharedkernel.application.QueryHandler

class FindTransferHandler(
    private val view: LedgerView,
) : QueryHandler<FindTransferQuery, MovementView?> {
    override val queryType = FindTransferQuery::class

    override suspend fun handle(query: FindTransferQuery) = view.transfer(query.userId, query.transferId)
}
