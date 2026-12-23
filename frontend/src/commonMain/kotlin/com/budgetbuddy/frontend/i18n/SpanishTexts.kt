package com.budgetbuddy.frontend.i18n

object SpanishTexts : Texts {
    override val navigation = "Principal"
    override val dashboard = "Dashboard"
    override val transactions = "Transacciones"
    override val accounts = "Cuentas"
    override val categories = "Categorías"
    override val recurring = "Recurrentes"
    override val budgets = "Presupuestos"
    override val import = "Importar"
    override val profile = "Perfil"
    override val logout = "Cerrar sesión"
    override val claim = "Tus gastos, ingresos y presupuestos en un solo sitio."
    override val claimDetail =
        "Importa los extractos de tu banco, programa los recibos que se repiten y mira cada mes " +
            "en qué se va tu dinero."
    override val localOnly = "Funciona en local · tus datos no salen de tu equipo"
    override val signIn = "Inicia sesión"
    override val email = "Email"
    override val password = "Contraseña"
    override val enter = "Entrar"
    override val language = "Idioma"
    override val noAccount = "¿No tienes cuenta?"
    override val registerLink = "Regístrate"
    override val createYourAccount = "Crea tu cuenta"
    override val haveAccount = "¿Ya tienes cuenta?"
    override val name = "Nombre"
    override val baseCurrency = "Moneda base"
    override val createAccount = "Crear cuenta"
    override val defaultCategoriesNote = "Creamos tus categorías por defecto para empezar."
    override val required = "Este campo es obligatorio."
    override val loading = "Cargando…"
    override val retry = "Reintentar"
    override val save = "Guardar"
    override val saved = "Guardado"
    override val profileTitle = "Perfil y preferencias"
    override val profileSubtitle = "Tu cuenta y cómo se ve la app"
    override val preferences = "Preferencias"
    override val theme = "Tema"
    override val themeSystem = "Según el sistema"
    override val themeLight = "Claro"
    override val themeDark = "Oscuro"
    override val dateFormat = "Formato de fecha"
    override val dayMonthYear = "dd/mm/aaaa"
    override val monthDayYear = "mm/dd/aaaa"
    override val yearMonthDay = "aaaa-mm-dd"
    override val firstDayOfWeek = "Primer día de la semana"
    override val monday = "Lunes"
    override val saturday = "Sábado"
    override val sunday = "Domingo"
    override val baseCurrencyNote = "Solo se puede cambiar antes de tu primera transacción."
    override val sessionExpired = "Tu sesión ha caducado. Vuelve a entrar."
    override val errorInvalidCredentials = "Email o contraseña incorrectos."
    override val errorEmailTaken = "Ya hay una cuenta con ese email."
    override val errorInvalidEmail = "Escribe un email válido."
    override val errorWeakPassword = "Necesita al menos 10 caracteres y no puede ser tu email."
    override val errorInvalidName = "Escribe un nombre de hasta 80 caracteres."
    override val errorCurrencyLocked = "Ya tienes transacciones: la moneda base no se puede cambiar."
    override val errorConflict = "Los datos han cambiado mientras tanto. Inténtalo de nuevo."
    override val errorNotFound = "No se ha encontrado."
    override val errorInvalidRequest = "Los datos no son válidos."
    override val errorNetwork = "No se puede conectar con el servidor."
    override val errorUnexpected = "Algo ha fallado. Inténtalo de nuevo."
    override val cancel = "Cancelar"
    override val edit = "Editar"
    override val delete = "Borrar"
    override val all = "Todas"
    override val anyKind = "Ingresos y gastos"
    override val expense = "Gasto"
    override val income = "Ingreso"
    override val expenses = "Gastos"
    override val incomes = "Ingresos"
    override val type = "Tipo"
    override val dialogKeys = "Ctrl + Intro guarda · Esc cierra"
    override val previous = "Anterior"
    override val next = "Siguiente"
    override val accountsSubtitle = "Saldo de cada cuenta, calculado con sus transacciones"
    override val newAccount = "Nueva cuenta"
    override val editAccount = "Editar cuenta"
    override val openingBalance = "Saldo inicial"
    override val openingBalanceNote = "Negativo si debes dinero, por ejemplo −50,00."
    override val netWorth = "Patrimonio neto"
    override val netWorthNote = "Suma de los saldos de tus cuentas"
    override val seeTransactions = "Ver movimientos"
    override val noAccounts = "Aún no tienes cuentas"
    override val noAccountsNote = "Crea la primera: el banco, la tarjeta o el efectivo que llevas encima."
    override val typeBank = "Cuenta corriente"
    override val typeCash = "Efectivo"
    override val typeCard = "Tarjeta"
    override val typeSavings = "Cuenta de ahorro"
    override val typeInvestment = "Inversión"
    override val categoriesSubtitle = "En qué gastas y de dónde vienen tus ingresos"
    override val newCategory = "Nueva categoría"
    override val editCategory = "Editar categoría"
    override val color = "Color"
    override val noCategories = "Aún no hay ninguna"
    override val category = "Categoría"
    override val account = "Cuenta"
    override val transactionsSubtitle = "Todos tus movimientos, con filtros que se mantienen al navegar"
    override val newTransaction = "Nueva transacción"
    override val editTransaction = "Editar transacción"
    override val search = "Buscar"
    override val description = "Descripción"
    override val month = "Mes"
    override val allMonths = "Todos los meses"
    override val date = "Fecha"
    override val amount = "Importe"
    override val noTransactions = "No hay transacciones aquí"
    override val noTransactionsNote = "Registra la primera o cambia los filtros."
    override val clearFilters = "Quitar filtros"
    override val deleteTransactionQuestion = "¿Borrar esta transacción? El saldo de la cuenta se recalcula."
    override val yesDelete = "Sí, borrar"
    override val needAccountAndCategory = "Antes necesitas una cuenta y una categoría."

    override fun transactionTotals(
        shown: String,
        total: Int,
        income: String,
        expenses: String,
    ): String = "$shown de $total transacciones · Ingresos $income · Gastos $expenses"

    override val errorAmount = "Escribe un importe mayor que cero, como 12,50."
    override val errorBalance = "Escribe un importe, como 1200,00."

    override fun errorDate(example: String): String = "Escribe una fecha válida, como $example."

    override val errorColor = "Elige un color."
    override val errorDescription = "La descripción admite hasta 200 caracteres."
    override val errorCategoryName = "Ya tienes una categoría con ese nombre."
    override val errorAccountMissing = "Elige una de tus cuentas."
    override val errorCategoryMissing = "Elige una de tus categorías."
    override val monthNames =
        listOf(
            "Enero",
            "Febrero",
            "Marzo",
            "Abril",
            "Mayo",
            "Junio",
            "Julio",
            "Agosto",
            "Septiembre",
            "Octubre",
            "Noviembre",
            "Diciembre",
        )
}
