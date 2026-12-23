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
