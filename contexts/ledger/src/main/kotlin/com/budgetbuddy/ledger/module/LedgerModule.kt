package com.budgetbuddy.ledger.module

import java.time.Clock

import com.budgetbuddy.ledger.application.handler.AccountProjectionHandler
import com.budgetbuddy.ledger.application.handler.ApplyRuleHandler
import com.budgetbuddy.ledger.application.handler.ArchiveAccountHandler
import com.budgetbuddy.ledger.application.handler.CategoryProjectionHandler
import com.budgetbuddy.ledger.application.handler.ChangeCategoryColorHandler
import com.budgetbuddy.ledger.application.handler.ChangeCategoryIconHandler
import com.budgetbuddy.ledger.application.handler.ChangeOpeningBalanceHandler
import com.budgetbuddy.ledger.application.handler.ChangeRuleCategoryHandler
import com.budgetbuddy.ledger.application.handler.ConvertTransactionHandler
import com.budgetbuddy.ledger.application.handler.ConvertTransferHandler
import com.budgetbuddy.ledger.application.handler.CountRuleMatchesHandler
import com.budgetbuddy.ledger.application.handler.CountTransactionsHandler
import com.budgetbuddy.ledger.application.handler.CreateCategoryHandler
import com.budgetbuddy.ledger.application.handler.CreateRecurrenceHandler
import com.budgetbuddy.ledger.application.handler.CreateRuleHandler
import com.budgetbuddy.ledger.application.handler.DefaultCategoriesHandler
import com.budgetbuddy.ledger.application.handler.DeleteCategoryHandler
import com.budgetbuddy.ledger.application.handler.DeleteRuleHandler
import com.budgetbuddy.ledger.application.handler.DeleteTransactionHandler
import com.budgetbuddy.ledger.application.handler.DeleteTransferHandler
import com.budgetbuddy.ledger.application.handler.ExportMovementsHandler
import com.budgetbuddy.ledger.application.handler.FindTransactionHandler
import com.budgetbuddy.ledger.application.handler.FindTransferHandler
import com.budgetbuddy.ledger.application.handler.GenerateDueOccurrencesHandler
import com.budgetbuddy.ledger.application.handler.ImportTransactionsHandler
import com.budgetbuddy.ledger.application.handler.ListAccountsHandler
import com.budgetbuddy.ledger.application.handler.ListCategoriesHandler
import com.budgetbuddy.ledger.application.handler.ListMovementsHandler
import com.budgetbuddy.ledger.application.handler.ListRecurrencesHandler
import com.budgetbuddy.ledger.application.handler.ListRulesHandler
import com.budgetbuddy.ledger.application.handler.ListSpendingToReviewHandler
import com.budgetbuddy.ledger.application.handler.MarkTransactionPaidHandler
import com.budgetbuddy.ledger.application.handler.OccurrenceGenerator
import com.budgetbuddy.ledger.application.handler.OpenAccountHandler
import com.budgetbuddy.ledger.application.handler.OrderProjectionHandler
import com.budgetbuddy.ledger.application.handler.PurchaseSplitter
import com.budgetbuddy.ledger.application.handler.ReassignTransactionsHandler
import com.budgetbuddy.ledger.application.handler.RecordSplitHandler
import com.budgetbuddy.ledger.application.handler.RecordTransactionHandler
import com.budgetbuddy.ledger.application.handler.RecordTransferHandler
import com.budgetbuddy.ledger.application.handler.RecurrenceDetailsFactory
import com.budgetbuddy.ledger.application.handler.RecurrenceProjectionHandler
import com.budgetbuddy.ledger.application.handler.RenameAccountHandler
import com.budgetbuddy.ledger.application.handler.RenameCategoryHandler
import com.budgetbuddy.ledger.application.handler.ReopenTransactionHandler
import com.budgetbuddy.ledger.application.handler.RestoreAccountHandler
import com.budgetbuddy.ledger.application.handler.RestoreTransactionHandler
import com.budgetbuddy.ledger.application.handler.RestoreTransferHandler
import com.budgetbuddy.ledger.application.handler.ReviewStatementHandler
import com.budgetbuddy.ledger.application.handler.RuleMatches
import com.budgetbuddy.ledger.application.handler.RuleProjectionHandler
import com.budgetbuddy.ledger.application.handler.SkipOccurrenceHandler
import com.budgetbuddy.ledger.application.handler.SplitTransactionHandler
import com.budgetbuddy.ledger.application.handler.StopRecurrenceHandler
import com.budgetbuddy.ledger.application.handler.TransactionDetailsFactory
import com.budgetbuddy.ledger.application.handler.TransactionProjectionHandler
import com.budgetbuddy.ledger.application.handler.TransferProjectionHandler
import com.budgetbuddy.ledger.application.handler.UpdateRecurrenceHandler
import com.budgetbuddy.ledger.application.handler.UpdateTransactionHandler
import com.budgetbuddy.ledger.application.handler.UpdateTransferHandler
import com.budgetbuddy.ledger.application.handler.UsersWithDueOccurrencesHandler
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.RecurrenceView
import com.budgetbuddy.ledger.application.port.RuleView
import com.budgetbuddy.ledger.infrastructure.persistence.EventSourcedAccountRepository
import com.budgetbuddy.ledger.infrastructure.persistence.EventSourcedCategorizationRuleRepository
import com.budgetbuddy.ledger.infrastructure.persistence.EventSourcedCategoryRepository
import com.budgetbuddy.ledger.infrastructure.persistence.EventSourcedRecurrenceRepository
import com.budgetbuddy.ledger.infrastructure.persistence.EventSourcedTransactionRepository
import com.budgetbuddy.ledger.infrastructure.persistence.EventSourcedTransferRepository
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
    recurrenceView: RecurrenceView,
    ruleView: RuleView,
) : ContextModule {
    private val accountRepository = EventSourcedAccountRepository(eventStore)
    private val categoryRepository = EventSourcedCategoryRepository(eventStore)
    private val transactionRepository = EventSourcedTransactionRepository(eventStore)
    private val transactionDetails = TransactionDetailsFactory(accountRepository, categoryRepository)
    private val purchaseSplitter = PurchaseSplitter(transactionRepository, transactionDetails)
    private val transferRepository = EventSourcedTransferRepository(eventStore)
    private val ruleRepository = EventSourcedCategorizationRuleRepository(eventStore)
    private val recurrenceRepository = EventSourcedRecurrenceRepository(eventStore)
    private val recurrenceDetails = RecurrenceDetailsFactory(accountRepository, categoryRepository)
    private val occurrences = OccurrenceGenerator(recurrenceRepository, transactionRepository, clock)
    private val ruleMatches = RuleMatches(view, ruleView)
    // kordon:repositories

    override val commandHandlers: List<CommandHandler<*, *>> =
        listOf(
            OpenAccountHandler(accountRepository),
            RenameAccountHandler(accountRepository),
            CreateCategoryHandler(categoryRepository, view),
            RenameCategoryHandler(categoryRepository, view),
            ChangeCategoryColorHandler(categoryRepository),
            RecordTransactionHandler(transactionRepository, transactionDetails),
            UpdateTransactionHandler(transactionRepository, accountRepository, transactionDetails),
            DeleteTransactionHandler(transactionRepository, accountRepository),
            ArchiveAccountHandler(accountRepository, view, recurrenceView),
            RestoreAccountHandler(accountRepository),
            DeleteCategoryHandler(
                categoryRepository,
                transactionRepository,
                recurrenceRepository,
                ruleRepository,
                view,
                recurrenceView,
                ruleView,
            ),
            MarkTransactionPaidHandler(transactionRepository),
            SkipOccurrenceHandler(transactionRepository),
            ImportTransactionsHandler(
                transactionRepository,
                transferRepository,
                accountRepository,
                transactionDetails,
                view,
            ),
            RecordTransferHandler(transferRepository, accountRepository),
            UpdateTransferHandler(transferRepository, accountRepository),
            DeleteTransferHandler(transferRepository, accountRepository),
            CreateRecurrenceHandler(recurrenceRepository, recurrenceDetails, occurrences, clock),
            UpdateRecurrenceHandler(recurrenceRepository, recurrenceDetails, occurrences),
            StopRecurrenceHandler(recurrenceRepository),
            GenerateDueOccurrencesHandler(recurrenceRepository, recurrenceView, occurrences, clock),
            CreateRuleHandler(ruleRepository, categoryRepository, ruleView),
            DeleteRuleHandler(ruleRepository),
            ChangeCategoryIconHandler(categoryRepository),
            RestoreTransactionHandler(transactionRepository, accountRepository, categoryRepository),
            RestoreTransferHandler(transferRepository, accountRepository),
            ReopenTransactionHandler(transactionRepository, accountRepository),
            ReassignTransactionsHandler(transactionRepository, accountRepository, categoryRepository),
            ApplyRuleHandler(ruleRepository, transactionRepository, ruleMatches),
            SplitTransactionHandler(transactionRepository, accountRepository, transactionDetails, purchaseSplitter),
            RecordSplitHandler(transactionRepository, transactionDetails, purchaseSplitter),
            ChangeOpeningBalanceHandler(accountRepository),
            ConvertTransactionHandler(transactionRepository, transferRepository, accountRepository),
            ConvertTransferHandler(transferRepository, transactionRepository, accountRepository, transactionDetails),
            ChangeRuleCategoryHandler(ruleRepository, categoryRepository),
            // kordon:command-handlers
        )
    override val queryHandlers: List<QueryHandler<*, *>> =
        listOf(
            ListAccountsHandler(view),
            ListCategoriesHandler(view),
            ListMovementsHandler(view),
            ExportMovementsHandler(view),
            FindTransactionHandler(view),
            CountTransactionsHandler(view),
            ListRecurrencesHandler(recurrenceView),
            UsersWithDueOccurrencesHandler(recurrenceView, clock),
            ListRulesHandler(ruleView),
            ReviewStatementHandler(view, ruleView),
            CountRuleMatchesHandler(ruleMatches),
            FindTransferHandler(view),
            ListSpendingToReviewHandler(view, clock),
            // kordon:query-handlers
        )
    override val eventHandlers: List<EventHandler<*>> =
        listOf(
            AccountProjectionHandler(view),
            CategoryProjectionHandler(view),
            TransactionProjectionHandler(view),
            TransferProjectionHandler(view),
            OrderProjectionHandler(view),
            RecurrenceProjectionHandler(recurrenceView),
            RuleProjectionHandler(ruleView),
            DefaultCategoriesHandler(categoryRepository),
            // kordon:event-handlers
        )
}
