package com.budgetbuddy.frontend.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class Language(
    val code: String,
    val label: String,
) {
    SPANISH("es", "Español"),
    ENGLISH("en", "English"),
    ;

    val texts: Texts get() = if (this == SPANISH) SpanishTexts else EnglishTexts

    companion object {
        fun of(code: String?): Language = entries.firstOrNull { it.code == code } ?: SPANISH
    }
}

/** Every text of the interface. A missing translation does not compile. */
interface Texts {
    val navigation: String
    val dashboard: String
    val transactions: String
    val accounts: String
    val categories: String
    val recurring: String
    val budgets: String
    val import: String
    val profile: String
    val logout: String
    val claim: String
    val localOnly: String
    val signIn: String
    val email: String
    val password: String
    val enter: String
    val language: String
    val registerLink: String
    val createYourAccount: String
    val haveAccount: String
    val name: String
    val baseCurrency: String
    val createAccount: String
    val defaultCategoriesNote: String
    val required: String
    val loading: String
    val retry: String
    val save: String
    val saved: String
    val profileTitle: String
    val profileSubtitle: String
    val preferences: String
    val theme: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val dateFormat: String
    val dayMonthYear: String
    val monthDayYear: String
    val yearMonthDay: String
    val firstDayOfWeek: String
    val monday: String
    val saturday: String
    val sunday: String
    val baseCurrencyNote: String
    val sessionExpired: String
    val errorInvalidCredentials: String
    val errorEmailTaken: String
    val errorInvalidEmail: String
    val errorWeakPassword: String
    val errorInvalidName: String
    val errorCurrencyLocked: String
    val errorConflict: String
    val errorNotFound: String
    val errorInvalidRequest: String
    val errorNetwork: String
    val errorUnexpected: String
    val cancel: String
    val edit: String
    val delete: String
    val all: String
    val expense: String
    val income: String
    val expenses: String
    val incomes: String
    val type: String
    val dialogKeys: String
    val previous: String
    val next: String
    val accountsSubtitle: String
    val newAccount: String
    val editAccount: String
    val openingBalance: String
    val openingBalanceNote: String
    val netWorth: String
    val seeTransactions: String
    val noAccounts: String
    val noAccountsNote: String
    val typeBank: String
    val typeCash: String
    val typeCard: String
    val typeSavings: String
    val typeInvestment: String
    val categoriesSubtitle: String
    val newCategory: String
    val editCategory: String
    val color: String
    val noCategories: String
    val category: String
    val account: String
    val newTransaction: String
    val editTransaction: String
    val search: String
    val description: String
    val month: String
    val date: String
    val amount: String
    val noTransactions: String
    val noTransactionsNote: String
    val clearFilters: String
    val deleteTransactionQuestion: String
    val yesDelete: String
    val needAccountAndCategory: String

    fun transactionTotals(
        total: Int,
        income: String,
        expenses: String,
    ): String

    val errorAmount: String
    val errorBalance: String

    fun errorDate(example: String): String

    val errorColor: String
    val errorDescription: String
    val errorCategoryName: String
    val errorAccountMissing: String
    val errorCategoryMissing: String
    val previousMonth: String
    val nextMonth: String
    val transfer: String
    val transfers: String
    val fromAccount: String
    val toAccount: String
    val pending: String
    val fromRecurrence: String
    val imported: String
    val exportCsv: String
    val status: String
    val close: String
    val archive: String
    val archived: String
    val restore: String
    val archiveNote: String
    val deleteCategory: String
    val moveTo: String
    val deleteCategoryNote: String

    fun transactionCount(count: Int): String

    val errorAccountArchived: String
    val errorAccountBalance: String
    val errorAccountInUse: String
    val errorCategoryInUse: String
    val errorReplacement: String
    val errorNotPending: String
    val errorSameAccount: String
    val errorPeriod: String
    val errorRecurrenceStopped: String
    val errorRuleText: String
    val errorRuleTaken: String
    val errorNotAnExpense: String
    val errorWrongPassword: String
    val errorUnreadableFile: String
    val errorTooManyRows: String
    val errorTooLarge: String
    val errorTooManyAttempts: String
    val errorAlreadyImported: String
    val dashboardSubtitle: String
    val balance: String

    fun comparedTo(
        percent: String,
        month: String,
    ): String

    fun nothingBefore(month: String): String

    fun savingsRate(percent: Int): String

    val overspent: String
    val noMovement: String

    val forecast: String

    fun about(amount: String): String

    val noForecast: String
    val today: String
    val spendingByCategory: String
    val noSpending: String
    val others: String
    val noBudgetsYet: String
    val manageBudgets: String
    val latestTransactions: String
    val seeAll: String

    fun budgetsSubtitle(month: String): String

    val newBudget: String
    val editBudget: String
    val budgeted: String
    val spent: String
    val available: String
    val monthlyLimit: String

    fun spentOf(
        spent: String,
        limit: String,
        percent: Int,
    ): String

    fun left(amount: String): String

    fun over(amount: String): String

    val budgetsNote: String
    val noBudgetsNote: String
    val allBudgeted: String
    val removeBudget: String
    val recurringSubtitle: String
    val newRecurrence: String
    val editRecurrence: String
    val toConfirm: String
    val toConfirmNote: String
    val confirm: String
    val skip: String
    val scheduled: String
    val frequency: String
    val nextDate: String
    val ended: String
    val weekly: String
    val monthly: String
    val yearly: String

    fun weeklyOn(day: String): String

    fun monthlyOn(day: Int): String

    fun yearlyOn(
        day: Int,
        month: String,
    ): String

    val startsOn: String
    val endsOn: String
    val stop: String
    val stopQuestion: String
    val yesStop: String
    val noRecurrences: String
    val noRecurrencesNote: String
    val recurrenceNote: String
    val paidThisMonth: String
    val importTitle: String
    val importSubtitle: String
    val rules: String
    val stepFile: String
    val stepColumns: String
    val stepReview: String
    val chooseFile: String
    val otherFile: String
    val fileNote: String
    val columnNote: String

    fun columnName(number: Int): String

    val notChosen: String
    val chooseColumns: String
    val origin: String

    val duplicated: String
    val unreadableRow: String
    val byYou: String
    val noCategory: String
    val goesTo: String
    val maybeRepeated: String
    val leaveOut: String
    val notAnExpense: String
    val notAnIncome: String

    fun similarOn(date: String): String

    fun maybeRepeatedNote(count: Int): String

    fun transferTo(account: String): String

    fun transferFrom(account: String): String

    fun importCounts(
        total: Int,
        duplicated: Int,
        missing: Int,
    ): String

    val createRules: String

    fun importRows(count: Int): String

    fun categorizeFirst(count: Int): String

    fun importDone(count: Int): String

    val importNeedsAccount: String
    val ruleText: String
    val addRule: String
    val noRules: String
    val rulesNote: String
    val changePassword: String
    val currentPassword: String
    val newPassword: String
    val passwordNote: String
    val passwordChanged: String
    val assistants: String
    val assistantsNote: String
    val newToken: String
    val tokenName: String
    val scope: String
    val scopeRead: String
    val scopeWrite: String
    val issuedOn: String
    val revoke: String

    fun revokeQuestion(name: String): String

    val revokeAll: String
    val revokeAllQuestion: String
    val yesRevoke: String
    val noTokens: String
    val yourToken: String
    val tokenOnce: String
    val copy: String
    val copied: String
    val done: String
    val lastCalls: String
    val noCalls: String
    val tool: String
    val whenCalled: String
    val result: String
    val worked: String
    val createToken: String
    val loadFailed: String
    val yourMoney: String

    fun inTheMonth(amount: String): String

    val oneYear: String
    val outlook: String
    val alerts: String

    fun exceededBy(amount: String): String

    fun reached(percent: Int): String

    fun endOfYear(year: String): String

    fun savingPace(amount: String): String

    fun spendingPace(amount: String): String

    fun sameAs(month: String): String

    val spentInTotal: String
    val incomeAndExpenses: String
    val tabGeneral: String
    val tabComparison: String
    val tabHistory: String
    val tabFunds: String
    val tabAccount: String
    val tabLots: String
    val tabOptions: String
    val tabFile: String
    val tabReview: String
    val balanceOfYear: String

    fun ofLimit(amount: String): String

    fun hello(name: String): String

    val helloNote: String
    val stepAccount: String
    val stepAccountNote: String
    val stepImport: String
    val stepImportNote: String
    val stepBudget: String
    val stepBudgetNote: String
    val createBudget: String
    val chartNote: String

    fun dayOf(
        day: Int,
        month: String,
    ): String

    fun dayOfYear(
        day: Int,
        month: String,
        year: String,
    ): String

    val dueToday: String

    fun dueOn(day: String): String

    val icon: String

    fun deleteCategoryQuestion(name: String): String

    fun deleteCategoryMoves(count: Int): String

    val moveAndDelete: String

    fun nextOn(day: String): String

    val ruled: String
    val chooseCategory: String

    fun issuedDay(day: String): String

    fun expiresDay(day: String): String

    fun expiredDay(day: String): String

    val sample: String

    fun shownOf(
        shown: String,
        total: Int,
    ): String

    /** What each icon of a category shows, by the name it is stored with. */
    val iconNames: Map<String, String>
    val waiting: String
    val more: String
    val back: String
    val newOne: String
    val newBudgetShort: String

    fun activeCount(count: Int): String

    fun categoryCount(count: Int): String

    fun waitingCount(count: Int): String

    fun availableIn(month: String): String

    fun missingTitle(count: Int): String

    val theRest: String
    val rulesShort: String
    val showPassword: String
    val hidePassword: String
    val passwordHint: String
    val openCalendar: String
    val clearSearch: String

    fun seeAllOf(count: Int): String

    val confirmAll: String

    fun confirmAllQuestion(
        count: Int,
        total: String,
    ): String

    val issuedToday: String
    val undo: String
    val undone: String
    val dismiss: String
    val expenseSaved: String
    val incomeSaved: String
    val transferSaved: String

    fun nameConfirmed(name: String): String

    fun nameSkipped(name: String): String

    fun nameDeleted(name: String): String

    fun allConfirmed(count: Int): String

    val transferDeleted: String

    fun byRule(text: String): String

    val errorWrongKind: String
    val select: String
    val stopSelecting: String
    val selectPage: String
    val selectNote: String
    val changeCategory: String

    fun selectedCount(count: Int): String

    fun newCategoryOf(count: Int): String

    fun movedTo(
        count: Int,
        category: String,
    ): String

    fun ruleOffer(
        count: Int,
        text: String,
    ): String

    fun applyRule(category: String): String

    fun balanceWithOpening(balance: String): String

    val errorStillPending: String
    val becomesTransfer: String
    val stopsBeingTransfer: String
    val alikeTitle: String
    val alikeRule: String
    val changeRules: String
    val categorySaved: String

    fun staleRulesTitle(count: Int): String

    fun staleRules(
        rules: List<String>,
        category: String,
    ): String

    fun alsoItsRule(rule: String): String

    val leaveThem: String
    val stopEditing: String
    val createCategoryHere: String
    val seeMissing: String
    val seeAllRows: String

    fun bringMoney(amount: String): String

    val dontBringMoney: String
    val thisYear: String
    val twelveMonths: String
    val everything: String
    val previousPeriod: String
    val nextPeriod: String
    val choosePeriod: String
    val betweenDates: String
    val fromDay: String
    val toDay: String
    val errorDatesOrder: String
    val balanceOfPeriod: String
    val twelveMonthsBefore: String
    val periodBefore: String
    val monthlyAverage: String
    val saving: String
    val nothingToCompare: String
    val nothingToCompareNote: String
    val before: String
    val inPeriod: String
    val noFundsThen: String

    fun wholeYear(year: Int): String

    fun sameDatesOf(year: Int): String

    fun inThePeriod(amount: String): String

    fun perMonth(amount: String): String

    fun spendingAgainst(period: String): String

    fun beforeIt(amount: String): String

    val duplicate: String
    val searchEverywhere: String
    val split: String
    val addPart: String
    val removePart: String
    val partOfPurchase: String

    fun restGoesTo(
        amount: String,
        category: String,
    ): String

    val errorTooMuch: String
    val errorInvalidSplit: String
    val comparison: String
    val average: String
    val difference: String

    fun comparisonNote(count: Int): String

    fun averageOf(amount: String): String

    val goals: String
    val goalsSubtitle: String
    val newGoal: String
    val newGoalShort: String
    val editGoal: String
    val noGoals: String
    val noGoalsNote: String
    val goalName: String
    val goalTarget: String
    val goalDue: String
    val goalSource: String
    val goalByHand: String
    val goalSaved: String
    val goalAccountNote: String

    fun goalMonthly(amount: String): String

    val goalReached: String

    fun goalOverdue(amount: String): String

    fun goalUntil(month: String): String

    val goalNeedMonthly: String

    fun goalCount(count: Int): String

    val goalDeleted: String
    val completeGoal: String
    val completedGoals: String
    val goalCompleted: String
    val reopenGoal: String
    val goalReopened: String

    fun goalCompletedOn(
        day: String,
        saved: String,
        target: String,
    ): String

    val errorPastDate: String
    val investments: String
    val investmentsSubtitle: String
    val loadPrices: String
    val newOrder: String
    val newOrderShort: String
    val noFunds: String
    val noFundsNote: String
    val newFund: String
    val editFund: String
    val needInvestmentAccount: String
    val needInvestmentAccountNote: String
    val goToAccounts: String
    val fundsValue: String
    val noValue: String
    val noValueNote: String

    fun withPriceOf(day: String): String

    fun countedAtCost(count: Int): String

    fun unsold(
        gain: String,
        share: String,
    ): String

    fun shareUnsold(share: String): String

    val whatTheyAreWorth: String
    val whatTheyCost: String
    val waitingMoney: String
    val waitingMoneyNote: String
    val seeAccount: String
    val seeAccounts: String
    val funds: String
    val fund: String

    fun fundCount(count: Int): String

    val units: String

    fun unitsOf(units: String): String

    fun unitsAt(
        units: String,
        price: String,
    ): String

    val orders: String
    val noOrders: String
    val noOrdersNote: String
    val purchase: String
    val sale: String

    fun paidFrom(account: String): String

    val value: String

    fun eachOn(
        price: String,
        day: String,
    ): String

    fun orderCount(
        buys: Int,
        sales: Int,
    ): String

    val cost: String
    val costNote: String
    val gain: String
    val lots: String
    val lotsNote: String
    val noUnits: String
    val unitsLeft: String
    val price: String
    val worthNow: String
    val unitPrice: String
    val addPrice: String
    val addPriceTitle: String
    val editPrice: String
    val loadCsv: String
    val correct: String
    val noPrices: String
    val noPricesNote: String
    val priceDeleted: String
    val isinNote: String
    val payingAccount: String
    val payingAccountNote: String
    val changedAccountNote: String
    val editOrder: String
    val chargedOn: String
    val paidOn: String
    val chargedAmount: String
    val paidAmount: String
    val priceOfUnit: String
    val waitingAfter: String
    val missingMoney: String
    val settledNote: String
    val saveAnyway: String
    val deleteOrder: String
    val deleteOrderNote: String
    val orderDeleted: String
    val loadPricesSubtitle: String
    val pricesFileNote: String
    val choosePriceColumns: String
    val priceColumnNote: String
    val isinColumnNote: String
    val stepPrices: String

    fun priceCounts(
        total: Int,
        new: Int,
        changed: Int,
        repeated: Int,
        unusable: Int,
    ): String

    val whatHappens: String
    val newPrice: String
    val changedPrice: String
    val repeatedPrice: String
    val unknownFund: String

    fun wasBefore(price: String): String

    fun loadCount(count: Int): String

    val nothingToLoad: String

    fun pricesLoaded(count: Int): String

    val inAccounts: String
    val inBalance: String
    val inFunds: String
    val unsoldGain: String
    val forecastFundsNote: String

    fun percentOf(number: String): String

    val errorIsin: String
    val errorIsinTaken: String
    val errorNotInEuros: String
    val errorUnits: String
    val errorPrice: String
    val errorFutureDate: String
    val errorNotEnoughUnits: String
    val errorOrderRepeated: String

    val see: String
    val sales: String

    fun salesOf(year: Int): String

    val salesSubtitle: String

    fun noSales(year: Int): String

    val noSalesNote: String

    fun gainedIn(count: Int): String

    val proceeds: String
    val boughtOn: String

    fun boughtDay(day: String): String

    fun moneyCameOn(day: String): String

    val salesNote: String
    val previousYear: String
    val nextYear: String
    val executedOn: String
    val executedNote: String
    val errorExecutedAfterSettled: String

    val budgetOver: String
    val budgetSpent: String
    val budgetNear: String
    val budgetGood: String

    val dayNames: List<String>
    val monthNames: List<String>

    /** A month name inside a sentence: Spanish writes it in lower case. */
    fun inSentence(monthName: String): String

    fun percent(value: Int): String

    val assistant: String
    val connectClaudeCode: String
    val connectClaudeDesktop: String
    val connectCodex: String
    val connectOpen: String
    val backups: String
    val backupsNote: String
    val noBackups: String
    val backupFolderMissing: String

    fun backupFolder(path: String): String

    fun allBackups(count: Int): String

    val backupDaily: String
    val backupManual: String
    val backupBeforeUpdate: String
    val backupBeforeRestore: String
    val backUpNow: String
    val backedUp: String
    val changeFolder: String
    val restoreFile: String

    fun restoreQuestion(name: String): String

    val yesRestore: String
    val restored: String
    val errorBackup: String
    val errorBackupPassword: String
    val encryptBackups: String
    val backupPassword: String
    val repeatPassword: String
    val errorRepeatPassword: String
    val encryptNote: String
    val changeBackupPassword: String
    val stopEncrypting: String
    val stopEncryptingQuestion: String
    val encrypted: String
    val backupsEncrypted: String
    val startWithComputer: String
    val no: String
    val yesHidden: String

    fun installedVersion(version: String): String

    val starting: String

    fun startFailed(logs: String): String

    fun portTaken(port: Int): String

    val recover: String
    val recoverNote: String
    val trayOpen: String
    val trayAdd: String
    val trayBackUp: String
    val trayQuit: String

    /** [last] is when the last backup was made, or null. */
    fun trayWorks(last: String?): String

    fun today(hour: String): String

    val trayDown: String
    val trayDownNote: String
    val trayBack: String
    val trayStillOpen: String

    val tabAbout: String
    val aboutNote: String
    val peopleAtHome: String
    val dependents: String
    val housing: String
    val work: String
    val notSaid: String
    val debtTotal: String
    val debtMonthly: String
    val debtInterest: String
    val cushionWanted: String
    val aboutFreeNote: String
    val aboutFreeHint: String
    val shareAbout: String
    val shareAboutNote: String
    val yourFigures: String
    val usualIncome: String
    val usualExpense: String
    val usualSaving: String
    val repeatsMonthly: String
    val availableNow: String
    val cushionNow: String
    val noFigures: String
    val tabScheduled: String
    val aiWarning: String
    val toReview: String
    val toReviewNote: String
    val nothingToReview: String
    val nothingToReviewNote: String
    val scopeAdvice: String
    val scopePropose: String
    val scopeAdviceNote: String
    val scopeReadNote: String
    val scopeProposeNote: String
    val scopeWriteNote: String
    val connectLmStudio: String
    val proposals: String
    val proposalsNote: String
    val approve: String
    val discard: String
    val proposalApproved: String
    val proposalDiscarded: String
    val errorAbout: String
    val errorTooManyProposals: String

    /** By the name of each in the API. */
    val housingNames: Map<String, String>
    val workNames: Map<String, String>
    val toolNames: Map<String, String>
    val argumentNames: Map<String, String>
    val valueNames: Map<String, String>

    fun averageOf(
        from: String,
        to: String,
    ): String

    fun monthsLong(months: String): String

    fun everyMonth(amount: String): String

    fun priceRose(
        before: String,
        now: String,
    ): String

    fun bankFee(times: Int): String

    fun maybeTwice(day: String): String

    fun inAYear(amount: String): String

    fun proposalsWaiting(count: Int): String

    fun proposedBy(
        name: String,
        day: String,
    ): String
}

val LocalTexts =
    staticCompositionLocalOf<Texts> {
        SpanishTexts
    }
