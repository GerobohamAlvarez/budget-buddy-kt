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
    val monthNames: List<String>
}

val LocalTexts = staticCompositionLocalOf<Texts> { SpanishTexts }
