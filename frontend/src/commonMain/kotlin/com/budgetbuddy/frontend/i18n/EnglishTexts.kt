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
    override val previousMonth = "Previous month"
    override val nextMonth = "Next month"
    override val transfer = "Transfer"
    override val transfers = "Transfers"
    override val fromAccount = "From"
    override val toAccount = "To"
    override val pending = "Pending"
    override val fromRecurrence = "Recurring"
    override val imported = "Imported"
    override val exportCsv = "Export CSV"
    override val status = "Status"
    override val close = "Close"
    override val archive = "Archive"
    override val archived = "Archived"
    override val restore = "Restore"
    override val archiveNote =
        "An account is archived with a zero balance and no recurring transactions. It keeps its history."
    override val deleteCategory = "Delete category"
    override val moveTo = "Move its transactions to"
    override val deleteCategoryNote = "Its recurring transactions and rules move too, and its budget is removed."

    override fun transactionCount(count: Int): String = "$count transactions"

    override val errorAccountArchived = "The account is archived. Restore it to use it."
    override val errorAccountBalance = "To archive it, its balance must be zero. Move the money with a transfer first."
    override val errorAccountInUse = "It has active recurring or pending transactions. Settle them first."
    override val errorCategoryInUse = "This category is in use: choose where its transactions go."
    override val errorReplacement = "Choose another category of the same kind."
    override val errorNotPending = "This transaction is no longer pending."
    override val errorSameAccount = "Choose two different accounts."
    override val errorPeriod = "The end date cannot be before the start date."
    override val errorRecurrenceStopped = "This recurring transaction has already stopped."
    override val errorRuleText = "The text of the rule needs between 2 and 80 characters."
    override val errorRuleTaken = "You already have a rule with that text."
    override val errorNotAnExpense = "Only expense categories have a budget."
    override val errorWrongPassword = "The current password is not right."
    override val errorUnreadableFile =
        "The file cannot be read. It must be a CSV with a date, a description and an amount."
    override val errorTooManyRows = "The file has too many rows: import it in parts of up to 5,000."
    override val dashboardSubtitle = "Your finances this month"
    override val balance = "Balance"
    override val pendingOfMonth = "Pending this month"

    override fun comparedTo(
        percent: String,
        month: String,
    ): String = "$percent compared to $month"

    override fun nothingBefore(month: String): String = "No data for $month"

    override fun savingsRate(percent: Int): String = "You save $percent% of your income"

    override val overspent = "You spend more than your income"
    override val noMovement = "Nothing this month"

    override fun pendingCount(count: Int): String = "$count to confirm · they do not count yet"

    override val nothingPending = "Nothing to confirm"
    override val forecast = "Forecast for the end of the year"

    override fun about(amount: String): String = "about $amount"

    override fun inYourAccounts(date: String): String = "in your accounts on $date"

    override fun forecastNote(
        months: Int,
        amount: String,
    ): String =
        "From your last $months months, your balance changes by about $amount a month. It is an estimate: it does not know about future expenses."

    override val noForecast =
        "It takes three closed months with transactions to estimate your balance at the end of the year."
    override val today = "Today"
    override val actual = "Actual"
    override val projected = "Projected"
    override val spendingByCategory = "Spending by category"
    override val noSpending = "No expenses this month yet."
    override val others = "Others"
    override val noBudgetsYet = "You have no budgets yet."
    override val manageBudgets = "Manage"
    override val lastMonths = "Last 12 months"
    override val savedInPeriod = "Accumulated savings"
    override val latestTransactions = "Latest transactions"
    override val seeAll = "See all"
    override val welcome = "Start by creating your accounts"
    override val welcomeNote = "The bank, the card or the cash. Then record your expenses or import a statement."

    override fun budgetsExceeded(names: String): String = "You are over the budget of $names."

    override fun budgetsNear(names: String): String = "You have spent more than 80% in $names."

    override fun budgetsSubtitle(month: String): String = "Monthly limit by category · $month"

    override val newBudget = "New budget"
    override val editBudget = "Edit budget"
    override val budgeted = "Budgeted"
    override val spent = "Spent"
    override val available = "Available"
    override val monthlyLimit = "Monthly limit"
    override val levelOnTrack = "On track"
    override val levelWarning = "Over 80%"
    override val levelExceeded = "Exceeded"

    override fun spentOf(
        spent: String,
        limit: String,
        percent: Int,
    ): String = "$spent of $limit · $percent%"

    override fun left(amount: String): String = "$amount left"

    override fun over(amount: String): String = "$amount over"

    override val budgetsNote =
        "Budgets are monthly and do not carry over what is left. You are warned at 80% and at 100%."
    override val noBudgetsNote =
        "Set a limit to what you spend each month in a category and we warn you before you go over it."
    override val allBudgeted = "All your expense categories already have a budget."
    override val removeBudget = "Remove"
    override val recurringSubtitle = "Bills and salaries that repeat; each time they create a pending transaction"
    override val newRecurrence = "New recurring"
    override val editRecurrence = "Edit recurring"
    override val toConfirm = "To confirm"
    override val toConfirmNote = "They do not count in your balances until you confirm them."
    override val confirm = "Confirm"
    override val skip = "Skip"
    override val scheduled = "Scheduled"
    override val frequency = "Frequency"
    override val nextDate = "Next"
    override val ended = "Ended"
    override val weekly = "Weekly"
    override val monthly = "Monthly"
    override val yearly = "Yearly"

    override fun weeklyOn(day: String): String = "Weekly · $day"

    override fun monthlyOn(day: Int): String = "Monthly · day $day"

    override fun yearlyOn(
        day: Int,
        month: String,
    ): String = "Yearly · $day $month"

    override val startsOn = "Starts on"
    override val endsOn = "Ends on (optional)"
    override val stop = "Stop"
    override val stopQuestion = "Stop this recurring transaction? No more will be created; the existing ones stay."
    override val yesStop = "Yes, stop"
    override val noRecurrences = "You have no recurring transactions yet"
    override val noRecurrencesNote = "The rent, the salary or a subscription: schedule them once."
    override val recurrenceNote = "Changes only affect the dates that have not been created yet."
    override val paidThisMonth = "Paid this month"
    override val importTitle = "Import CSV"
    override val importSubtitle = "Upload a statement of your bank; the rules categorize it and duplicates are left out"
    override val rules = "Categorization rules"
    override val stepFile = "1 · File"
    override val stepColumns = "2 · Columns"
    override val stepReview = "3 · Review and import"
    override val chooseFile = "Choose file"
    override val otherFile = "Choose another"
    override val fileNote = "A CSV of up to 5,000 rows. The file is not kept."
    override val columnNote = "They are remembered for this account."

    override fun columnName(number: Int): String = "Column $number"

    override val notChosen = "Not chosen"
    override val chooseColumns = "Choose which columns have the date, the description and the amount."
    override val origin = "Source"

    override fun byRule(text: String): String = "Rule “$text”"

    override val duplicated = "Duplicate"
    override val toReview = "Review"
    override val unreadableRow = "Unreadable"
    override val byYou = "Chosen by you"
    override val noCategory = "No category"

    override fun importCounts(
        total: Int,
        duplicated: Int,
        missing: Int,
    ): String = "$total rows · $duplicated duplicates · $missing without a category"

    override val createRules = "Create rules with the categories I choose now"

    override fun importRows(count: Int): String = "Import $count transactions"

    override fun categorizeFirst(count: Int): String =
        "Choose a category for the $count selected rows without one, or clear them."

    override fun importDone(count: Int): String = "$count transactions have been imported."

    override val importNeedsAccount = "You need an account to import into first."
    override val ruleText = "If the description contains"
    override val addRule = "Add rule"
    override val noRules = "No rules yet. They apply to imports."
    override val rulesNote = "If several fit, the one with the longest text wins."
    override val changePassword = "Change password"
    override val currentPassword = "Current password"
    override val newPassword = "New password"
    override val passwordNote = "At least 10 characters. Your other sessions will end."
    override val passwordChanged = "Password changed"
    override val assistants = "Assistants (MCP)"
    override val assistantsNote =
        "A personal token lets an assistant like Claude read your data. With read and write it also records transactions; it never deletes."
    override val newToken = "New token"
    override val tokenName = "What it is for"
    override val scope = "Permission"
    override val scopeRead = "Read only"
    override val scopeWrite = "Read and write"
    override val issuedOn = "Created"
    override val revoke = "Revoke"

    override fun revokeQuestion(name: String): String = "Revoke “$name”? It stops working at once."

    override val yesRevoke = "Yes, revoke"
    override val noTokens = "No tokens yet."
    override val yourToken = "Your token"
    override val tokenOnce = "Copy it now: it is not shown again. To connect Claude Code:"
    override val copy = "Copy"
    override val copied = "Copied"
    override val done = "Done"
    override val lastCalls = "Latest calls of assistants"
    override val noCalls = "No assistant has used your data."
    override val tool = "Tool"
    override val whenCalled = "When (UTC)"
    override val result = "Result"
    override val worked = "OK"
    override val createToken = "Create token"
    override val dayNames =
        listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    override fun inSentence(monthName: String): String = monthName

    override fun percent(value: Int): String = "$value%"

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
