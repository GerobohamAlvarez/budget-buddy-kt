package com.budgetbuddy.ledger.module

import java.time.Clock

import com.budgetbuddy.ledger.application.handler.AccountProjectionHandler
import com.budgetbuddy.ledger.application.handler.CategoryProjectionHandler
import com.budgetbuddy.ledger.application.handler.ChangeCategoryColorHandler
import com.budgetbuddy.ledger.application.handler.CreateCategoryHandler
import com.budgetbuddy.ledger.application.handler.DeleteTransactionHandler
import com.budgetbuddy.ledger.application.handler.ListAccountsHandler
import com.budgetbuddy.ledger.application.handler.ListCategoriesHandler
import com.budgetbuddy.ledger.application.handler.ListTransactionsHandler
import com.budgetbuddy.ledger.application.handler.OpenAccountHandler
import com.budgetbuddy.ledger.application.handler.RecordTransactionHandler
import com.budgetbuddy.ledger.application.handler.RenameAccountHandler
import com.budgetbuddy.ledger.application.handler.RenameCategoryHandler
import com.budgetbuddy.ledger.application.handler.TransactionDetailsFactory
import com.budgetbuddy.ledger.application.handler.TransactionProjectionHandler
import com.budgetbuddy.ledger.application.handler.UpdateTransactionHandler
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.infrastructure.persistence.EventSourcedAccountRepository
import com.budgetbuddy.ledger.infrastructure.persistence.EventSourcedCategoryRepository
import com.budgetbuddy.ledger.infrastructure.persistence.EventSourcedTransactionRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.ContextModule
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.infrastructure.EventStore
// kordon:imports

/**
 * Wiring of the ledger context: its repositories and handlers, built with plain constructors.
 * `kordon add` inserts new lines above each `// kordon:` marker; keep the markers.
 */
class LedgerModule(
    eventStore: EventStore,
    clock: Clock,
    view: LedgerView,
) : ContextModule {
    private val accountRepository = EventSourcedAccountRepository(eventStore)
    private val categoryRepository = EventSourcedCategoryRepository(eventStore)
    private val transactionRepository = EventSourcedTransactionRepository(eventStore)
    private val transactionDetails = TransactionDetailsFactory(accountRepository, categoryRepository)
    // kordon:repositories

    override val commandHandlers: List<CommandHandler<*, *>> =
        listOf(
            OpenAccountHandler(accountRepository),
            RenameAccountHandler(accountRepository),
            CreateCategoryHandler(categoryRepository, view),
            RenameCategoryHandler(categoryRepository, view),
            ChangeCategoryColorHandler(categoryRepository),
            RecordTransactionHandler(transactionRepository, transactionDetails),
            UpdateTransactionHandler(transactionRepository, transactionDetails),
            DeleteTransactionHandler(transactionRepository),
            // kordon:command-handlers
        )
    override val queryHandlers: List<QueryHandler<*, *>> =
        listOf(
            ListAccountsHandler(view),
            ListCategoriesHandler(view),
            ListTransactionsHandler(view),
            // kordon:query-handlers
        )
    override val eventHandlers: List<EventHandler<*>> =
        listOf(
            AccountProjectionHandler(view),
            CategoryProjectionHandler(view),
            TransactionProjectionHandler(view),
            // kordon:event-handlers
        )
}
