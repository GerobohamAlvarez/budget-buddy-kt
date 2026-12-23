package com.budgetbuddy.frontend.i18n

object EnglishTexts : Texts {
    override val navigation = "Main"
    override val dashboard = "Dashboard"
    override val transactions = "Transactions"
    override val accounts = "Accounts"
    override val categories = "Categories"
    override val recurring = "Recurring"
    override val budgets = "Budgets"
    override val import = "Import"
    override val profile = "Profile"
    override val logout = "Sign out"
    override val claim = "Your expenses, income and budgets in one place."
    override val claimDetail =
        "Import your bank statements, schedule the bills that repeat and see where your money goes each month."
    override val localOnly = "Runs locally · your data never leaves your computer"
    override val signIn = "Sign in"
    override val email = "Email"
    override val password = "Password"
    override val enter = "Sign in"
    override val language = "Language"
    override val noAccount = "No account yet?"
    override val registerLink = "Sign up"
    override val createYourAccount = "Create your account"
    override val haveAccount = "Already have an account?"
    override val name = "Name"
    override val baseCurrency = "Base currency"
    override val createAccount = "Create account"
    override val defaultCategoriesNote = "We create default categories to get you started."
    override val required = "This field is required."
    override val loading = "Loading…"
    override val retry = "Try again"
    override val save = "Save"
    override val saved = "Saved"
    override val profileTitle = "Profile and preferences"
    override val profileSubtitle = "Your account and how the app looks"
    override val preferences = "Preferences"
    override val theme = "Theme"
    override val themeSystem = "Same as the system"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val dateFormat = "Date format"
    override val dayMonthYear = "dd/mm/yyyy"
    override val monthDayYear = "mm/dd/yyyy"
    override val yearMonthDay = "yyyy-mm-dd"
    override val firstDayOfWeek = "First day of the week"
    override val monday = "Monday"
    override val saturday = "Saturday"
    override val sunday = "Sunday"
    override val baseCurrencyNote = "It can only change before your first transaction."
    override val sessionExpired = "Your session has expired. Sign in again."
    override val errorInvalidCredentials = "Wrong email or password."
    override val errorEmailTaken = "There is already an account with that email."
    override val errorInvalidEmail = "Enter a valid email."
    override val errorWeakPassword = "It needs at least 10 characters and cannot be your email."
    override val errorInvalidName = "Enter a name of up to 80 characters."
    override val errorCurrencyLocked = "You already have transactions: the base currency cannot change."
    override val errorConflict = "The data changed meanwhile. Try again."
    override val errorNotFound = "Not found."
    override val errorInvalidRequest = "The data is not valid."
    override val errorNetwork = "Cannot reach the server."
    override val errorUnexpected = "Something went wrong. Try again."
    override val cancel = "Cancel"
    override val edit = "Edit"
    override val delete = "Delete"
    override val all = "All"
    override val anyKind = "Income and expenses"
    override val expense = "Expense"
    override val income = "Income"
    override val expenses = "Expenses"
    override val incomes = "Income"
    override val type = "Type"
    override val dialogKeys = "Ctrl + Enter saves · Esc closes"
    override val previous = "Previous"
    override val next = "Next"
    override val accountsSubtitle = "Balance of each account, from its transactions"
    override val newAccount = "New account"
    override val editAccount = "Edit account"
    override val openingBalance = "Opening balance"
    override val openingBalanceNote = "Negative if you owe money, for example −50.00."
    override val netWorth = "Net worth"
    override val netWorthNote = "Sum of the balances of your accounts"
    override val seeTransactions = "See transactions"
    override val noAccounts = "You have no accounts yet"
    override val noAccountsNote = "Create the first one: your bank, your card or the cash in your pocket."
    override val typeBank = "Bank account"
    override val typeCash = "Cash"
    override val typeCard = "Card"
    override val typeSavings = "Savings account"
    override val typeInvestment = "Investment"
    override val categoriesSubtitle = "What you spend on and where your income comes from"
    override val newCategory = "New category"
    override val editCategory = "Edit category"
    override val color = "Colour"
    override val noCategories = "None yet"
    override val category = "Category"
    override val account = "Account"
    override val transactionsSubtitle = "All your transactions, with filters that stay as you navigate"
    override val newTransaction = "New transaction"
    override val editTransaction = "Edit transaction"
    override val search = "Search"
    override val description = "Description"
    override val month = "Month"
    override val allMonths = "Every month"
    override val date = "Date"
    override val amount = "Amount"
    override val noTransactions = "No transactions here"
    override val noTransactionsNote = "Record the first one or change the filters."
    override val clearFilters = "Clear filters"
    override val deleteTransactionQuestion = "Delete this transaction? The account balance is recalculated."
    override val yesDelete = "Yes, delete"
    override val needAccountAndCategory = "You need an account and a category first."

    override fun transactionTotals(
        shown: String,
        total: Int,
        income: String,
        expenses: String,
    ): String = "$shown of $total transactions · Income $income · Expenses $expenses"

    override val errorAmount = "Enter an amount above zero, like 12.50."
    override val errorBalance = "Enter an amount, like 1200.00."

    override fun errorDate(example: String): String = "Enter a valid date, like $example."

    override val errorColor = "Choose a colour."
    override val errorDescription = "The description allows up to 200 characters."
    override val errorCategoryName = "You already have a category with that name."
    override val errorAccountMissing = "Choose one of your accounts."
    override val errorCategoryMissing = "Choose one of your categories."
    override val monthNames =
        listOf(
            "January",
            "February",
            "March",
            "April",
            "May",
            "June",
            "July",
            "August",
            "September",
            "October",
            "November",
            "December",
        )
}
