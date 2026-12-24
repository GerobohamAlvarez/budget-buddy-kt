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
    override val localOnly = "Runs locally · your data never leaves your computer"
    override val signIn = "Sign in"
    override val email = "Email"
    override val password = "Password"
    override val enter = "Sign in"
    override val language = "Language"
    override val registerLink = "Create an account"
    override val createYourAccount = "Create your account"
    override val haveAccount = "I already have an account"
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
    override val errorNetwork = "The app does not answer. Check that it is running and try again."
    override val errorUnexpected = "Something went wrong. Try again."
    override val cancel = "Cancel"
    override val edit = "Edit"
    override val delete = "Delete"
    override val all = "All"
    override val expense = "Expense"
    override val income = "Income"
    override val expenses = "Expenses"
    override val incomes = "Income"
    override val type = "Type"
    override val dialogKeys = "Ctrl + Enter saves · Esc closes"
    override val previous = "Previous"
    override val next = "Next"
    override val accountsSubtitle = "Balance of each account"
    override val newAccount = "New account"
    override val editAccount = "Edit account"
    override val openingBalance = "Opening balance"
    override val openingBalanceNote = "Negative if you owe money, for example −50.00."
    override val netWorth = "Net worth"
    override val seeTransactions = "See transactions"
    override val noAccounts = "You have no accounts yet"
    override val noAccountsNote = "Create the first one: your bank, your card or the cash in your pocket."
    override val typeBank = "Bank account"
    override val typeCash = "Cash"
    override val typeCard = "Card"
    override val typeSavings = "Savings account"
    override val typeInvestment = "Investment"
    override val categoriesSubtitle = "Click one to change its name, colour or icon"
    override val newCategory = "New category"
    override val editCategory = "Edit category"
    override val color = "Colour"
    override val noCategories = "None yet"
    override val category = "Category"
    override val account = "Account"
    override val newTransaction = "New transaction"
    override val editTransaction = "Edit transaction"
    override val search = "Search"
    override val description = "Description"
    override val month = "Month"
    override val date = "Date"
    override val amount = "Amount"
    override val noTransactions = "No transactions here"
    override val noTransactionsNote = "Record the first one or change the filters."
    override val clearFilters = "Clear filters"
    override val deleteTransactionQuestion = "Delete this transaction? The account balance is recalculated."
    override val yesDelete = "Yes, delete"
    override val needAccountAndCategory = "You need an account and a category first."

    override fun transactionTotals(
        total: Int,
        income: String,
        expenses: String,
    ): String = "${transactionCount(total)} · Income $income · Expenses $expenses"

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

    override fun transactionCount(count: Int): String =
        when (count) {
            0 -> "no transactions"
            1 -> "1 transaction"
            else -> "$count transactions"
        }

    override val errorAccountArchived = "The account is archived. Restore it to use it."
    override val errorAccountBalance =
        "To archive it, its balance must be zero. Move the money with a transfer first."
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
    override val errorTooLarge = "The file is too large: import it in parts."
    override val errorTooManyAttempts = "Too many attempts. Wait a few minutes and try again."
    override val errorAlreadyImported = "Some of these rows are already imported. Choose the file again."
    override val dashboardSubtitle = "Your finances this month"
    override val balance = "Balance"

    override fun comparedTo(
        percent: String,
        month: String,
    ): String = "$percent compared to $month"

    override fun nothingBefore(month: String): String = "No data for $month"

    override fun savingsRate(percent: Int): String = "You save $percent% of your income"

    override val overspent = "You spend more than your income"
    override val noMovement = "Nothing this month"

    override val forecast = "Forecast for the end of the year"

    override fun about(amount: String): String = "about $amount"

    override val noForecast =
        "It takes three closed months with transactions to estimate your balance at the end of the year."
    override val today = "Today"
    override val spendingByCategory = "Spending by category"
    override val noSpending = "No expenses this month yet."
    override val others = "Others"
    override val noBudgetsYet = "You have no budgets yet."
    override val manageBudgets = "Manage"
    override val latestTransactions = "Latest transactions"
    override val seeAll = "See all"

    override fun budgetsSubtitle(month: String): String = "Monthly limit by category · $month"

    override val newBudget = "New budget"
    override val editBudget = "Edit budget"
    override val budgeted = "Budgeted"
    override val spent = "Spent"
    override val available = "Available"
    override val monthlyLimit = "Monthly limit"

    override fun spentOf(
        spent: String,
        limit: String,
        percent: Int,
    ): String = "$spent of $limit · $percent%"

    override fun left(amount: String): String = "$amount left"

    override fun over(amount: String): String = "$amount over"

    override val budgetsNote = "What is left over does not add up. We warn you at 80% and at 100%."
    override val noBudgetsNote =
        "Set a limit to what you spend each month in a category and we warn you before you go over it."
    override val allBudgeted = "All your expense categories already have a budget."
    override val removeBudget = "Remove"
    override val recurringSubtitle = "Bills and salaries that repeat"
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

    override fun weeklyOn(day: String): String = "Every week, on $day"

    override fun monthlyOn(day: Int): String = "Every month, on day $day"

    override fun yearlyOn(
        day: Int,
        month: String,
    ): String = "Every year, on ${dayOf(day, month)}"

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
    override val importSubtitle = "Upload the statement of your bank"
    override val rules = "Categorization rules"
    override val stepFile = "1. File"
    override val stepColumns = "2. Columns"
    override val stepReview = "3. Review and import"
    override val chooseFile = "Choose file"
    override val otherFile = "Choose another"
    override val fileNote = "A CSV of up to 5,000 rows. The file is not kept."
    override val columnNote = "They are remembered for this account."

    override fun columnName(number: Int): String = "Column $number"

    override val notChosen = "Not chosen"
    override val chooseColumns = "Choose which columns have the date, the description and the amount."
    override val origin = "Source"

    override val duplicated = "Duplicate"
    override val unreadableRow = "Unreadable"
    override val byYou = "Chosen by you"
    override val noCategory = "No category"
    override val goesTo = "Goes to"
    override val maybeRepeated = "Repeated?"
    override val leaveOut = "Leave them out"
    override val notAnExpense = "Not an expense"
    override val notAnIncome = "Not an income"

    override fun similarOn(date: String): String = "There is one like it on $date"

    override fun maybeRepeatedNote(count: Int): String =
        if (count == 1) {
            "One row may be a transaction you already have, with another date."
        } else {
            "$count rows may be transactions you already have, with another date."
        }

    override fun transferTo(account: String): String = "To $account"

    override fun transferFrom(account: String): String = "From $account"

    override fun importCounts(
        total: Int,
        duplicated: Int,
        missing: Int,
    ): String = "$total rows · $duplicated duplicates · $missing without a category"

    override val createRules = "Keep as rules the categories I choose now"

    override fun importRows(count: Int): String = "Import $count transactions"

    override fun categorizeFirst(count: Int): String =
        if (count == 1) {
            "Choose the missing category to import."
        } else {
            "Choose the $count missing categories to import."
        }

    override fun importDone(count: Int): String = "$count transactions have been imported."

    override val importNeedsAccount = "You need an account to import into first."
    override val ruleText = "If the description contains"
    override val addRule = "Add rule"
    override val noRules = "No rules yet. They apply to imports and propose the category of what you record."
    override val rulesNote = "If several fit, the one with the longest text wins."
    override val changePassword = "Change password"
    override val currentPassword = "Current password"
    override val newPassword = "New password"
    override val passwordNote = "At least 10 characters. Your other sessions will end."
    override val passwordChanged = "Password changed"
    override val assistants = "Assistants (MCP)"
    override val assistantsNote =
        "With a token, an assistant like Claude or Codex reads your data and, if you want, records transactions. It " +
            "never deletes."
    override val newToken = "New token"
    override val tokenName = "What it is for"
    override val scope = "Permission"
    override val scopeRead = "Read only"
    override val scopeWrite = "Read and write"
    override val issuedOn = "Created"
    override val revoke = "Revoke"

    override fun revokeQuestion(name: String): String = "Revoke “$name”? It stops working at once."

    override val revokeAll = "Revoke all"
    override val revokeAllQuestion = "Revoke every token? No assistant will get in until you create another one."
    override val yesRevoke = "Yes, revoke"
    override val noTokens = "No tokens yet."
    override val yourToken = "Your token"
    override val tokenOnce = "Copy it now: it is not shown again. It lasts 180 days."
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
    override val loadFailed = "Your data could not be loaded"
    override val yourMoney = "Your money"

    override fun inTheMonth(amount: String): String = "$amount in the month"

    override val oneYear = "1 year"
    override val outlook = "Forecast"
    override val alerts = "Alerts"

    override fun exceededBy(amount: String): String = "is over by $amount"

    override fun reached(percent: Int): String = "is at $percent%"

    override fun endOfYear(year: String): String = "By the end of $year"

    override fun savingPace(amount: String): String = "If you keep saving about $amount a month. It is an estimate."

    override fun spendingPace(amount: String): String =
        "If you keep spending about $amount a month more than you earn. It is an estimate."

    override fun sameAs(month: String): String = "Same as $month"

    override val spentInTotal = "spent"
    override val incomeAndExpenses = "Income and expenses"
    override val tabGeneral = "Overview"
    override val tabComparison = "Comparison"
    override val tabHistory = "History"
    override val tabFunds = "Funds and orders"
    override val tabAccount = "Account"
    override val tabLots = "Purchases"
    override val tabOptions = "Options"
    override val tabFile = "1. File and columns"
    override val tabReview = "2. Review"
    override val balanceOfYear = "Balance of 12 months"

    override fun ofLimit(amount: String): String = "of $amount"

    override fun hello(name: String): String = "Hello, $name"

    override val helloNote = "Three steps and you will see your finances here"
    override val stepAccount = "Create your first account"
    override val stepAccountNote = "With the balance it has today."
    override val stepImport = "Bring your transactions"
    override val stepImportNote = "Import the CSV of your bank or type them."
    override val stepBudget = "Set a limit to what you spend"
    override val stepBudgetNote = "We warn you before you go over it."
    override val createBudget = "Create budget"
    override val chartNote = "The chart appears with your first account. The forecast, with three closed months."

    override fun dayOf(
        day: Int,
        month: String,
    ): String = "$month $day"

    override fun dayOfYear(
        day: Int,
        month: String,
        year: String,
    ): String = "${dayOf(day, month)}, $year"

    override val dueToday = "Due today"

    override fun dueOn(day: String): String = "Was due $day"

    override val icon = "Icon"

    override fun deleteCategoryQuestion(name: String): String = "Delete “$name”?"

    override fun deleteCategoryMoves(count: Int): String =
        "It has ${transactionCount(count)}. Choose the category they go to: none is lost."

    override val moveAndDelete = "Move and delete"

    override fun nextOn(day: String): String = "Next: $day"

    override val ruled = "By a rule"
    override val chooseCategory = "Choose category"

    override fun issuedDay(day: String): String = "Created on $day"

    override fun expiresDay(day: String): String = "Expires on $day"

    override fun expiredDay(day: String): String = "Expired on $day"

    override val sample = "Example"

    override fun shownOf(
        shown: String,
        total: Int,
    ): String = "$shown of $total"

    override val iconNames =
        mapOf(
            "flag" to "Goal",
            "savings" to "Savings",
            "shield" to "Protection",
            "food" to "Food",
            "home" to "Home",
            "leisure" to "Leisure",
            "clothes" to "Clothes",
            "transport" to "Transport",
            "health" to "Health",
            "work" to "Work",
            "sport" to "Sport",
            "energy" to "Energy",
            "screen" to "Screen",
            "travel" to "Travel",
            "gift" to "Gift",
            "education" to "Book",
            "car" to "Car",
            "refund" to "Refund",
            "other" to "Other",
        )
    override val waiting = "To confirm"
    override val more = "More"
    override val back = "Back"
    override val newOne = "New"
    override val newBudgetShort = "New"

    override fun activeCount(count: Int): String = "$count active"

    override fun categoryCount(count: Int): String = if (count == 1) "1 category" else "$count categories"

    override fun waitingCount(count: Int): String = if (count == 0) "Nothing to confirm" else "$count to confirm"

    override fun availableIn(month: String): String = "Available in $month"

    override fun missingTitle(count: Int): String =
        if (count ==
            1
        ) {
            "One category is missing"
        } else {
            "$count categories are missing"
        }

    override val theRest = "The rest"
    override val rulesShort = "Rules"
    override val showPassword = "Show password"
    override val hidePassword = "Hide password"
    override val passwordHint = "At least 10 characters."
    override val openCalendar = "Open calendar"
    override val clearSearch = "Clear search"

    override fun seeAllOf(count: Int): String = "See all ($count)"

    override val confirmAll = "Confirm all"

    override fun confirmAllQuestion(
        count: Int,
        total: String,
    ): String = "$count transactions will be confirmed, for a total of $total."

    override val issuedToday = "Created today"
    override val undo = "Undo"
    override val undone = "Undone"
    override val dismiss = "Dismiss notice"
    override val expenseSaved = "Expense saved"
    override val incomeSaved = "Income saved"
    override val transferSaved = "Transfer saved"

    override fun nameConfirmed(name: String): String = "$name confirmed"

    override fun nameSkipped(name: String): String = "$name skipped this time"

    override fun nameDeleted(name: String): String = "$name deleted"

    override fun allConfirmed(count: Int): String = "$count confirmed"

    override val transferDeleted = "Transfer deleted"

    override fun byRule(text: String): String = "By your rule “$text”"

    override val errorWrongKind = "The category is not of the same kind as the transactions."
    override val select = "Select"
    override val stopSelecting = "Stop selecting"
    override val selectPage = "Mark all on this page"
    override val selectNote = "Mark those whose category you want to change: only expenses or only income."
    override val changeCategory = "Change category"

    override fun selectedCount(count: Int): String = "$count marked"

    override fun newCategoryOf(count: Int): String =
        if (count ==
            1
        ) {
            "New category of 1 transaction"
        } else {
            "New category of $count transactions"
        }

    override fun movedTo(
        count: Int,
        category: String,
    ): String =
        if (count ==
            1
        ) {
            "1 transaction moved to $category"
        } else {
            "$count transactions moved to $category"
        }

    override fun ruleOffer(
        count: Int,
        text: String,
    ): String =
        if (count ==
            1
        ) {
            "You already have 1 transaction with “$text” in another category."
        } else {
            "You already have $count transactions with “$text” in another category."
        }

    override fun applyRule(category: String): String = "Move to $category"

    override fun balanceWithOpening(balance: String): String =
        "With that opening balance, today it would have $balance."

    override val errorStillPending = "Confirm it before making it a transfer."
    override val becomesTransfer = "Once saved it is a transfer: it no longer counts as an expense or income."
    override val stopsBeingTransfer = "Once saved it is no longer a transfer: it counts as an expense or income."
    override val alikeTitle = "Change the others too?"
    override val alikeRule = "Use that category in what I import next"
    override val changeRules = "Yes, change"
    override val categorySaved = "The change you have just made is already saved."

    override fun staleRulesTitle(count: Int): String =
        if (count == 1) "Change the rule too?" else "Change the rules too?"

    override fun staleRules(
        rules: List<String>,
        category: String,
    ): String {
        val names = rules.joinToString { "“$it”" }
        return if (rules.size == 1) {
            "When you import, your rule $names gives another category. Should it give $category from now on?"
        } else {
            "When you import, your rules $names give another category. Should they give $category from now on?"
        }
    }

    override fun alsoItsRule(rule: String): String = "Also change the rule “$rule” for what I import next"

    override val leaveThem = "Leave them as they are"
    override val stopEditing = "Stop editing"
    override val createCategoryHere = "+ New category"
    override val seeMissing = "See only those missing"
    override val seeAllRows = "See every row"

    override fun bringMoney(amount: String): String = "Also record a transfer of $amount from"

    override val dontBringMoney = "Do not record it"
    override val thisYear = "This year"
    override val twelveMonths = "12 months"
    override val everything = "All"
    override val previousPeriod = "Previous period"
    override val nextPeriod = "Next period"
    override val choosePeriod = "Choose period"
    override val betweenDates = "Between two dates"
    override val fromDay = "From"
    override val toDay = "To"
    override val errorDatesOrder = "The last day comes after the first one."
    override val balanceOfPeriod = "Balance of the period"
    override val twelveMonthsBefore = "the 12 months before"
    override val periodBefore = "the period before"
    override val monthlyAverage = "Average per month"
    override val saving = "Savings"
    override val nothingToCompare = "Nothing to compare with"
    override val nothingToCompareNote = "You have no expenses or income before this period."
    override val before = "Before"
    override val inPeriod = "In the period"
    override val noFundsThen = "You had no funds on those dates."

    override fun wholeYear(year: Int): String = "All of $year"

    override fun sameDatesOf(year: Int): String = "the same dates of $year"

    override fun inThePeriod(amount: String): String = "$amount in the period"

    override fun perMonth(amount: String): String = "$amount per month"

    override fun spendingAgainst(period: String): String = "Expenses against $period"

    override fun beforeIt(amount: String): String = "Before, $amount"

    override val duplicate = "Duplicate with the date of today"
    override val searchEverywhere = "Search in every month"
    override val split = "Divide between several categories"
    override val addPart = "Add another category"
    override val removePart = "Remove this part"
    override val partOfPurchase = "Divided"

    override fun restGoesTo(
        amount: String,
        category: String,
    ): String = "The rest, $amount, goes to $category."

    override val errorTooMuch = "The parts add up to more than the total."
    override val errorInvalidSplit = "A purchase is divided in two parts or more."
    override val comparison = "Against the usual"
    override val average = "Average"
    override val difference = "Difference"

    override fun comparisonNote(count: Int): String = "The average is that of the $count months before."

    override fun averageOf(amount: String): String = "Average: $amount"

    override val goals = "Goals"
    override val goalsSubtitle = "What you want to save, by when, and how much to put aside each month."
    override val newGoal = "New goal"
    override val newGoalShort = "New"
    override val editGoal = "Edit goal"
    override val noGoals = "No goals yet"
    override val noGoalsNote = "Set an amount and a date, and we tell you how much to save each month."
    override val goalName = "What are you saving for?"
    override val goalTarget = "How much you want"
    override val goalDue = "By when"
    override val goalSource = "What is saved"
    override val goalByHand = "I write it down"
    override val goalSaved = "Already saved"
    override val goalAccountNote = "The whole balance of that account counts."

    override fun goalMonthly(amount: String): String = "Put aside $amount a month"

    override val goalReached = "Reached"

    override fun goalOverdue(amount: String): String = "The date has passed and $amount is missing"

    override fun goalUntil(month: String): String = "By $month"

    override val goalNeedMonthly = "To save each month"

    override fun goalCount(count: Int): String = if (count == 1) "1 goal" else "$count goals"

    override val goalDeleted = "Goal deleted"
    override val completeGoal = "Complete"
    override val completedGoals = "Completed"
    override val goalCompleted = "Goal completed"
    override val reopenGoal = "Reopen"
    override val goalReopened = "Goal reopened"

    override fun goalCompletedOn(
        day: String,
        saved: String,
        target: String,
    ): String = "Completed on $day · $saved of $target"

    override val errorPastDate = "That date has already passed."
    override val investments = "Investments"
    override val investmentsSubtitle = "Your funds, the orders you record and what they are worth"
    override val loadPrices = "Load prices"
    override val newOrder = "New order"
    override val newOrderShort = "Order"
    override val noFunds = "No funds yet"
    override val noFundsNote = "Create a fund and record the orders that have already settled."
    override val newFund = "New fund"
    override val editFund = "Edit fund"
    override val needInvestmentAccount = "You need an investment account"
    override val needInvestmentAccountNote =
        "It is where the money you send to your broker waits until you invest it."
    override val goToAccounts = "Create account"
    override val fundsValue = "Value of your funds"
    override val noValue = "No value"
    override val noValueNote = "Load its price to know what it is worth."

    override fun withPriceOf(day: String): String = "With the price of $day"

    override fun countedAtCost(count: Int): String =
        "${if (count == 1) "One fund without a price counts" else "$count funds without a price count"} as what it cost"

    override fun unsold(
        gain: String,
        share: String,
    ): String = "$gain ($share) unsold"

    override fun shareUnsold(share: String): String = "$share unsold"

    override val whatTheyAreWorth = "What they are worth"
    override val whatTheyCost = "What they cost you"
    override val waitingMoney = "Waiting money"
    override val waitingMoneyNote =
        "In your investment account, not invested. If it is not what your broker says, something is " +
            "not recorded yet."
    override val seeAccount = "See the account"
    override val seeAccounts = "See the accounts"
    override val funds = "Funds"
    override val fund = "Fund"

    override fun fundCount(count: Int): String = if (count == 1) "1 fund" else "$count funds"

    override val units = "Units"

    override fun unitsOf(units: String): String = "$units units"

    override fun unitsAt(
        units: String,
        price: String,
    ): String = "$units units at $price"

    override val orders = "Orders"
    override val noOrders = "No orders yet"
    override val noOrdersNote = "Record your first purchase once it has settled."
    override val purchase = "Purchase"
    override val sale = "Sale"

    override fun paidFrom(account: String): String = "Paid from $account"

    override val value = "Value"

    override fun eachOn(
        price: String,
        day: String,
    ): String = "At $price each, $day"

    override fun orderCount(
        buys: Int,
        sales: Int,
    ): String = "${if (buys == 1) "1 purchase" else "$buys purchases"}, ${if (sales == 1) "1 sale" else "$sales sales"}"

    override val cost = "Cost"
    override val costNote = "Of what you still have"
    override val gain = "Gain"
    override val lots = "What you have, purchase by purchase"
    override val lotsNote = "When you sell, the oldest units go first."
    override val noUnits = "You have no units"
    override val unitsLeft = "Left"
    override val price = "Price"
    override val worthNow = "Worth now"
    override val unitPrice = "Unit price"
    override val addPrice = "Add one"
    override val addPriceTitle = "Add a unit price"
    override val editPrice = "Correct the unit price"
    override val loadCsv = "Load CSV"
    override val correct = "Correct"
    override val noPrices = "No prices yet"
    override val noPricesNote = "Add the last one, or load the CSV from the web of the fund."
    override val priceDeleted = "Price deleted"
    override val isinNote = "12 letters and digits. It is in the details of the fund."
    override val payingAccount = "Account that pays for it"
    override val payingAccountNote = "Purchases take money out of this account, and sales bring it back."
    override val changedAccountNote = "If you change it, new orders use it: earlier ones stay where they were."
    override val editOrder = "Correct the order"
    override val chargedOn = "Date of the charge"
    override val paidOn = "Date of the payment"
    override val chargedAmount = "Amount charged"
    override val paidAmount = "Amount paid"
    override val priceOfUnit = "Price per unit"
    override val waitingAfter = "Waiting money afterwards"
    override val missingMoney = "The account does not have that much. Is a transfer not recorded yet?"
    override val settledNote =
        "Record it once it has settled, with the exact amount. It is neither an expense nor an " +
            "income."
    override val saveAnyway = "Save anyway"
    override val deleteOrder = "Delete the order"
    override val deleteOrderNote = "The account goes back to how it was without it, and so do the units and the gain."
    override val orderDeleted = "Order deleted"
    override val loadPricesSubtitle = "The unit price of a fund, from a CSV"
    override val pricesFileNote = "A CSV with a date and a price in each row. The file is not kept."
    override val choosePriceColumns = "Choose which column has the date and which the price."
    override val priceColumnNote = "They are remembered for this fund."
    override val isinColumnNote = "The file has the ISIN: each row goes to its fund."
    override val stepPrices = "3. Review and load"

    override fun priceCounts(
        total: Int,
        new: Int,
        changed: Int,
        repeated: Int,
        unusable: Int,
    ): String =
        (if (total == 1) "1 row" else "$total rows") +
            ": $new new, $changed changed and $repeated you already have" +
            (if (unusable > 0) ". $unusable cannot be loaded" else "")

    override val whatHappens = "What happens"
    override val newPrice = "New"
    override val changedPrice = "Changes"
    override val repeatedPrice = "Repeated"
    override val unknownFund = "Unknown fund"

    override fun wasBefore(price: String): String = "It was $price"

    override fun loadCount(count: Int): String = if (count == 1) "Load 1 price" else "Load $count prices"

    override val nothingToLoad = "Nothing to load"

    override fun pricesLoaded(count: Int): String = if (count == 1) "1 price loaded" else "$count prices loaded"

    override val inAccounts = "In accounts"
    override val inBalance = "Balance"
    override val inFunds = "In funds"
    override val unsoldGain = "Unsold gain"
    override val forecastFundsNote = "The forecast counts the funds as what they cost you."

    override fun percentOf(number: String): String = "$number%"

    override val errorIsin = "That ISIN is not valid. Check that nothing is missing."
    override val errorIsinTaken = "You already have a fund with that ISIN."
    override val errorNotInEuros = "For now there are only funds in euros, and your currency is another one."
    override val errorUnits = "Write a number above zero, like 12.4200."
    override val errorPrice = "Write a price above zero, like 16.123."
    override val errorFutureDate = "That day has not come yet."
    override val errorNotEnoughUnits = "There were not that many units that day, for this sale or a later one."
    override val errorOrderRepeated =
        "There is an order just like it: same date, amount and units. If there are two, save it " +
            "anyway."

    override val see = "See"
    override val sales = "Sales"

    override fun salesOf(year: Int): String = "Sales $year"

    override val salesSubtitle = "What your sales gained, with the purchases each one comes from"

    override fun noSales(year: Int): String = "No sales in $year"

    override val noSalesNote = "Here you will see what each sale of that year gained."

    override fun gainedIn(count: Int): String = if (count == 1) "Gained in 1 sale" else "Gained in $count sales"

    override val proceeds = "Received"
    override val boughtOn = "Bought on"

    override fun boughtDay(day: String): String = "Bought on $day"

    override fun moneyCameOn(day: String): String = "Paid on $day"

    override val salesNote =
        "Each sale counts in the year it was executed or, without that date, in the year it was paid. " +
            "Compare it with the tax report of your broker before you declare it."
    override val previousYear = "Previous year"
    override val nextYear = "Next year"
    override val executedOn = "Executed on (optional)"
    override val executedNote =
        "The day of the price you got. It is the one that counts in Sales; if you leave it empty, that " +
            "of the charge or payment does."
    override val errorExecutedAfterSettled = "It cannot be after the charge or payment."

    override val budgetOver = "Over the limit"
    override val budgetSpent = "At the limit"
    override val budgetNear = "Near the limit"
    override val budgetGood = "On track"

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

    override val assistant = "Assistant"
    override val connectClaudeCode = "To connect Claude Code, paste this in a terminal:"
    override val connectClaudeDesktop =
        "To connect Claude Desktop, add this to its claude_desktop_config.json file. It needs Node.js " +
            "installed; Claude Code and Codex do not."
    override val connectCodex =
        "To connect Codex, add this at the end of .codex\\config.toml, in your user folder, and open it again:"
    override val connectOpen = "Budget Buddy has to be open, even if only next to the clock."
    override val backups = "Backups"
    override val backupsNote =
        "One is made each day and another before each update. They have the data of every user of this " +
            "computer. If the folder is in another disk or in the cloud, they also help if the " +
            "computer breaks."
    override val noBackups = "There are no backups yet."
    override val backupFolderMissing =
        "The folder of the backups is not there. Connect the disk or choose another one."

    override fun backupFolder(path: String): String = "Folder: $path"

    override fun allBackups(count: Int): String = "See all $count"

    override val backupDaily = "Daily"
    override val backupManual = "Made by hand"
    override val backupBeforeUpdate = "Before an update"
    override val backupBeforeRestore = "Before a restore"
    override val backUpNow = "Back up now"
    override val backedUp = "Backup made"
    override val changeFolder = "Change the folder"
    override val restoreFile = "Restore from a file"

    override fun restoreQuestion(name: String): String =
        "The data of every user will be replaced with those of “$name”. What there is now is backed up " +
            "first, and you will have to sign in again. Assistants will need a new token."

    override val yesRestore = "Yes, restore"
    override val restored = "Data restored. Sign in with the email and password you had in that backup."
    override val errorBackup = "It could not be completed. Your data are as they were."
    override val errorBackupPassword =
        "That is not the password of this backup, or the file is damaged. Your data are as they " +
            "were."
    override val encryptBackups =
        "Encrypt the backups"
    override val backupPassword =
        "Password of the backups"
    override val repeatPassword =
        "Repeat the password"
    override val errorRepeatPassword =
        "The two passwords are not the same."
    override val encryptNote =
        "This computer remembers it. In another one, or if you delete the data of the app, you will " +
            "have to write it to restore. If you forget it, nobody can open those backups. The ones you " +
            "already have stay as they are."
    override val changeBackupPassword =
        "Change the password of the backups"
    override val stopEncrypting =
        "Stop encrypting"
    override val stopEncryptingQuestion =
        "New backups will open without a password. Those already encrypted will still need it, also " +
            "in this computer."
    override val encrypted =
        "encrypted"
    override val backupsEncrypted =
        "New backups are encrypted with your password."
    override val startWithComputer = "Open when the computer starts"
    override val no = "No"
    override val yesHidden = "Yes, next to the clock"

    override fun installedVersion(version: String): String = "Version $version"

    override val starting = "Getting your data ready…"

    override fun startFailed(logs: String): String = "Your data could not be opened. The details are in $logs"

    override fun portTaken(port: Int): String =
        "Another program is using the port $port, which Budget Buddy needs. Close it and try again."

    override val recover = "Recover the last backup"
    override val recoverNote =
        "If it still does not open, you can go back to the last backup. The current data are not deleted: " +
            "they are put aside in another folder."
    override val trayOpen = "Open Budget Buddy"
    override val trayAdd = "Add a transaction"
    override val trayBackUp = "Back up now"
    override val trayQuit = "Quit"

    override fun trayWorks(last: String?): String =
        if (last == null) "Working · no backups yet" else "Working · last backup $last"

    override fun today(hour: String): String = "today $hour"

    override val trayDown = "Your data do not answer"
    override val trayDownNote = "Your data stopped answering. They are being opened again."
    override val trayBack = "Your data work again. If something was not saved, repeat it."
    override val trayStillOpen = "It is still open here, next to the clock, for your assistants and the backups."

    override val tabAbout = "About you"
    override val aboutNote = "All of it is optional. It lets an assistant give you advice without guessing."
    override val peopleAtHome = "People at home"
    override val dependents = "Depend on you"
    override val housing = "Housing"
    override val work = "Work"
    override val notSaid = "Not said"
    override val debtTotal = "Debts in all"
    override val debtMonthly = "You pay a month"
    override val debtInterest = "Interest (%)"
    override val cushionWanted = "Cushion, in months"
    override val aboutFreeNote = "Anything else it should know"
    override val aboutFreeHint = "For example: I do not want to leave the gym"
    override val shareAbout = "Share it with my assistants"
    override val shareAboutNote = "If your assistant works over the internet, its company gets these data."
    override val yourFigures = "What your figures say"
    override val usualIncome = "Income a month"
    override val usualExpense = "Expenses a month"
    override val usualSaving = "Savings a month"
    override val repeatsMonthly = "Repeats every month"
    override val availableNow = "Available in accounts"
    override val cushionNow = "It would last you"
    override val noFigures = "There are no transactions to work with yet."
    override val tabScheduled = "Scheduled"
    override val aiWarning =
        "Your AI provider may see, keep or use the data that your assistant reads. Budget Buddy does not control " +
            "what it does with them: use it with care and at your own risk."
    override val toReview = "To review"
    override val toReviewNote = "Expenses of the last year that you may not need. They are suspicions: you decide."
    override val nothingToReview = "Nothing to review"
    override val nothingToReviewNote = "Subscriptions, price rises, fees and possible repeated charges show up here."
    override val scopeAdvice = "Only advice"
    override val scopePropose = "Proposes and you approve"
    override val scopeAdviceNote =
        "A few tools with the figures worked out. It cannot change anything. The best for a " +
            "local AI."
    override val scopeReadNote = "It sees all your transactions. It cannot change anything."
    override val scopeProposeNote = "It sees everything. What it wants to change waits here until you approve it."
    override val scopeWriteNote = "It sees and changes your data without asking you in the app. It never deletes."
    override val connectLmStudio =
        "In LM Studio, open mcp.json and add this. If you already have other servers, copy " +
            "only the budget-buddy part. In that chat, turn off the tools that open web pages: a " +
            "malicious text could use them to take your data out."
    override val proposals = "Proposals to approve"
    override val proposalsNote = "None of this has changed yet."
    override val approve = "Approve"
    override val discard = "Discard"
    override val proposalApproved = "Change approved"
    override val proposalDiscarded = "Proposal discarded"
    override val errorAbout = "Check the numbers: one of them cannot be. The note takes up to 500 characters."
    override val errorTooManyProposals = "There are too many proposals waiting."
    override val housingNames =
        mapOf(
            "rent" to "Rent",
            "mortgage" to "Mortgage",
            "owned" to "Paid off",
            "with_others" to "With family or others",
        )
    override val workNames =
        mapOf(
            "permanent" to "Permanent",
            "temporary" to "Temporary",
            "self_employed" to "Self-employed",
            "student" to "Student",
            "unemployed" to "Unemployed",
            "retired" to "Retired",
        )
    override val toolNames =
        mapOf(
            "record_expense" to "Record an expense",
            "record_income" to "Record an income",
            "categorize_transaction" to "Change the category",
            "categorize_transactions" to "Change the category of several",
            "mark_recurring_paid" to "Confirm a pending payment",
            "convert_transaction" to "Convert a movement",
            "create_transfer" to "Record a transfer",
            "update_transfer" to "Change a transfer",
            "create_category" to "Create a category",
            "create_rule" to "Create a rule",
            "set_opening_balance" to "Change the opening balance",
            "propose_about_user" to "Change \"About you\"",
        )
    override val argumentNames =
        mapOf(
            "amountMinor" to "Amount",
            "account" to "Account",
            "fromAccount" to "From",
            "toAccount" to "To",
            "otherAccount" to "Other account",
            "category" to "Category",
            "description" to "Description",
            "date" to "Date",
            "name" to "Name",
            "kind" to "Kind",
            "to" to "Convert to",
            "text" to "Text",
            "applyToExisting" to "Apply to the existing ones",
            "color" to "Colour",
            "icon" to "Icon",
            "people" to "People at home",
            "dependents" to "Depend on you",
            "housing" to "Housing",
            "work" to "Work",
            "debtMinor" to "Debts in all",
            "debtMonthlyMinor" to "You pay a month",
            "cushionMonths" to "Cushion, in months",
        )
    override val valueNames =
        mapOf(
            "expense" to "Expense",
            "income" to "Income",
            "transfer" to "Transfer",
            "true" to "Yes",
            "false" to "No",
        )

    override fun averageOf(
        from: String,
        to: String,
    ): String = "Average from $from to $to"

    override fun monthsLong(months: String): String = "$months months"

    override fun everyMonth(amount: String): String = "Every month $amount"

    override fun priceRose(
        before: String,
        now: String,
    ): String = "It went up from $before to $now a month"

    override fun bankFee(times: Int): String =
        if (times ==
            1
        ) {
            "Fee · once this year"
        } else {
            "Fee · $times times this year"
        }

    override fun maybeTwice(day: String): String = "Charged twice? · $day"

    override fun inAYear(amount: String): String = "$amount a year"

    override fun proposalsWaiting(count: Int): String =
        if (count ==
            1
        ) {
            "1 proposal of your assistant"
        } else {
            "$count proposals of your assistant"
        }

    override fun proposedBy(
        name: String,
        day: String,
    ): String = "$name · $day"
}
