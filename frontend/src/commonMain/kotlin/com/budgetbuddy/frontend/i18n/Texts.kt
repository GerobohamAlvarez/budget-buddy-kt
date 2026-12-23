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
    val claimDetail: String
    val localOnly: String
    val signIn: String
    val email: String
    val password: String
    val enter: String
    val language: String
    val noAccount: String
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
    val anyKind: String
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
    val netWorthNote: String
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
    val transactionsSubtitle: String
    val newTransaction: String
    val editTransaction: String
    val search: String
    val description: String
    val month: String
    val allMonths: String
    val date: String
    val amount: String
    val noTransactions: String
    val noTransactionsNote: String
    val clearFilters: String
    val deleteTransactionQuestion: String
    val yesDelete: String
    val needAccountAndCategory: String

    fun transactionTotals(
        shown: String,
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
    val dashboardSubtitle: String
    val balance: String
    val pendingOfMonth: String

    fun comparedTo(
        percent: String,
        month: String,
    ): String

    fun nothingBefore(month: String): String

    fun savingsRate(percent: Int): String

    val overspent: String
    val noMovement: String

    fun pendingCount(count: Int): String

    val nothingPending: String
    val forecast: String

    fun about(amount: String): String

    fun inYourAccounts(date: String): String

    fun forecastNote(
        months: Int,
        amount: String,
    ): String

    val noForecast: String
    val today: String
    val actual: String
    val projected: String
    val spendingByCategory: String
    val noSpending: String
    val others: String
    val noBudgetsYet: String
    val manageBudgets: String
    val lastMonths: String
    val savedInPeriod: String
    val latestTransactions: String
    val seeAll: String
    val welcome: String
    val welcomeNote: String

    fun budgetsExceeded(names: String): String

    fun budgetsNear(names: String): String

    fun budgetsSubtitle(month: String): String

    val newBudget: String
    val editBudget: String
    val budgeted: String
    val spent: String
    val available: String
    val monthlyLimit: String
    val levelOnTrack: String
    val levelWarning: String
    val levelExceeded: String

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

    fun byRule(text: String): String

    val duplicated: String
    val toReview: String
    val unreadableRow: String
    val byYou: String
    val noCategory: String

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
    val dayNames: List<String>
    val monthNames: List<String>

    /** A month name inside a sentence: Spanish writes it in lower case. */
    fun inSentence(monthName: String): String

    fun percent(value: Int): String
}

val LocalTexts = staticCompositionLocalOf<Texts> { SpanishTexts }
