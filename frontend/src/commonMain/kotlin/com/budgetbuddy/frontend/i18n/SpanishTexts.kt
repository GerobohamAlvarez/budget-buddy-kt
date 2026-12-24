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
    override val localOnly = "Funciona en local · tus datos no salen de tu equipo"
    override val signIn = "Inicia sesión"
    override val email = "Email"
    override val password = "Contraseña"
    override val enter = "Entrar"
    override val language = "Idioma"
    override val registerLink = "Crear una cuenta"
    override val createYourAccount = "Crea tu cuenta"
    override val haveAccount = "Ya tengo cuenta"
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
    override val errorNetwork = "La app no responde. Comprueba que está en marcha y vuelve a intentarlo."
    override val errorUnexpected = "Algo ha fallado. Inténtalo de nuevo."
    override val cancel = "Cancelar"
    override val edit = "Editar"
    override val delete = "Borrar"
    override val all = "Todas"
    override val expense = "Gasto"
    override val income = "Ingreso"
    override val expenses = "Gastos"
    override val incomes = "Ingresos"
    override val type = "Tipo"
    override val dialogKeys = "Ctrl + Intro guarda · Esc cierra"
    override val previous = "Anterior"
    override val next = "Siguiente"
    override val accountsSubtitle = "Saldo de cada cuenta"
    override val newAccount = "Nueva cuenta"
    override val editAccount = "Editar cuenta"
    override val openingBalance = "Saldo inicial"
    override val openingBalanceNote = "Negativo si debes dinero, por ejemplo −50,00."
    override val netWorth = "Patrimonio neto"
    override val seeTransactions = "Ver transacciones"
    override val noAccounts = "Aún no tienes cuentas"
    override val noAccountsNote = "Crea la primera: el banco, la tarjeta o el efectivo que llevas encima."
    override val typeBank = "Cuenta corriente"
    override val typeCash = "Efectivo"
    override val typeCard = "Tarjeta"
    override val typeSavings = "Cuenta de ahorro"
    override val typeInvestment = "Inversión"
    override val categoriesSubtitle = "Pulsa una para cambiar su nombre, color o icono"
    override val newCategory = "Nueva categoría"
    override val editCategory = "Editar categoría"
    override val color = "Color"
    override val noCategories = "Aún no hay ninguna"
    override val category = "Categoría"
    override val account = "Cuenta"
    override val newTransaction = "Nueva transacción"
    override val editTransaction = "Editar transacción"
    override val search = "Buscar"
    override val description = "Descripción"
    override val month = "Mes"
    override val date = "Fecha"
    override val amount = "Importe"
    override val noTransactions = "No hay transacciones aquí"
    override val noTransactionsNote = "Registra la primera o cambia los filtros."
    override val clearFilters = "Quitar filtros"
    override val deleteTransactionQuestion = "¿Borrar esta transacción? El saldo de la cuenta se recalcula."
    override val yesDelete = "Sí, borrar"
    override val needAccountAndCategory = "Antes necesitas una cuenta y una categoría."

    override fun transactionTotals(
        total: Int,
        income: String,
        expenses: String,
    ): String = "${transactionCount(total)} · Ingresos $income · Gastos $expenses"

    override val errorAmount = "Escribe un importe mayor que cero, como 12,50."
    override val errorBalance = "Escribe un importe, como 1200,00."

    override fun errorDate(example: String): String = "Escribe una fecha válida, como $example."

    override val errorColor = "Elige un color."
    override val errorDescription = "La descripción admite hasta 200 caracteres."
    override val errorCategoryName = "Ya tienes una categoría con ese nombre."
    override val errorAccountMissing = "Elige una de tus cuentas."
    override val errorCategoryMissing = "Elige una de tus categorías."
    override val previousMonth = "Mes anterior"
    override val nextMonth = "Mes siguiente"
    override val transfer = "Transferencia"
    override val transfers = "Transferencias"
    override val fromAccount = "Desde"
    override val toAccount = "Hacia"
    override val pending = "Pendiente"
    override val fromRecurrence = "Recurrente"
    override val imported = "Importada"
    override val exportCsv = "Exportar CSV"
    override val status = "Estado"
    override val close = "Cerrar"
    override val archive = "Archivar"
    override val archived = "Archivadas"
    override val restore = "Restaurar"
    override val archiveNote = "Una cuenta se archiva con saldo cero y sin recurrentes. Conserva su historial."
    override val deleteCategory = "Borrar categoría"
    override val moveTo = "Mover sus transacciones a"
    override val deleteCategoryNote = "También se mueven sus recurrentes y reglas, y su presupuesto se quita."

    override fun transactionCount(count: Int): String =
        when (count) {
            0 -> "sin transacciones"
            1 -> "1 transacción"
            else -> "$count transacciones"
        }

    override val errorAccountArchived = "La cuenta está archivada. Restáurala para usarla."
    override val errorAccountBalance =
        "Para archivarla, el saldo tiene que ser cero. Mueve antes el dinero con una transferencia."
    override val errorAccountInUse = "Tiene recurrentes activas o transacciones pendientes. Resuélvelas antes."
    override val errorCategoryInUse = "Esta categoría está en uso: elige a cuál se mueve lo que tiene."
    override val errorReplacement = "Elige otra categoría del mismo tipo."
    override val errorNotPending = "Esta transacción ya no está pendiente."
    override val errorSameAccount = "Elige dos cuentas distintas."
    override val errorPeriod = "La fecha de fin no puede ser anterior a la de inicio."
    override val errorRecurrenceStopped = "Esta recurrente ya está detenida."
    override val errorRuleText = "El texto de la regla necesita entre 2 y 80 caracteres."
    override val errorRuleTaken = "Ya tienes una regla con ese texto."
    override val errorNotAnExpense = "Solo las categorías de gasto tienen presupuesto."
    override val errorWrongPassword = "La contraseña actual no es correcta."
    override val errorUnreadableFile =
        "No se puede leer el archivo. Tiene que ser un CSV con cabecera o con fecha, descripción e importe."
    override val errorTooManyRows = "El archivo tiene demasiadas filas: impórtalo en partes de hasta 5.000."
    override val errorTooLarge = "El archivo es demasiado grande: impórtalo en partes."
    override val errorTooManyAttempts = "Demasiados intentos. Espera unos minutos y vuelve a probar."
    override val errorAlreadyImported = "Alguna de estas filas ya se ha importado. Elige otra vez el archivo."
    override val dashboardSubtitle = "Resumen de tus finanzas del mes"
    override val balance = "Balance"

    override fun comparedTo(
        percent: String,
        month: String,
    ): String = "$percent frente a $month"

    override fun nothingBefore(month: String): String = "Sin datos de $month"

    override fun savingsRate(percent: Int): String = "Ahorras el $percent % de lo que ingresas"

    override val overspent = "Gastas más de lo que ingresas"
    override val noMovement = "Sin movimientos este mes"

    override val forecast = "Previsión a final de año"

    override fun about(amount: String): String = "unos $amount"

    override val noForecast = "Hacen falta tres meses cerrados con movimientos para estimar tu saldo a final de año."
    override val today = "Hoy"
    override val spendingByCategory = "Gasto por categoría"
    override val noSpending = "Aún no hay gastos este mes."
    override val others = "Otras"
    override val noBudgetsYet = "Aún no tienes presupuestos."
    override val manageBudgets = "Gestionar"
    override val latestTransactions = "Últimas transacciones"
    override val seeAll = "Ver todas"

    override fun budgetsSubtitle(month: String): String = "Límite mensual por categoría · $month"

    override val newBudget = "Nuevo presupuesto"
    override val editBudget = "Editar presupuesto"
    override val budgeted = "Presupuestado"
    override val spent = "Gastado"
    override val available = "Disponible"
    override val monthlyLimit = "Límite mensual"

    override fun spentOf(
        spent: String,
        limit: String,
        percent: Int,
    ): String = "$spent de $limit · $percent %"

    override fun left(amount: String): String = "Quedan $amount"

    override fun over(amount: String): String = "Te pasas en $amount"

    override val budgetsNote = "No acumulan lo que sobra. Te avisamos al llegar al 80 % y al 100 %."
    override val noBudgetsNote =
        "Pon un límite a lo que gastas al mes en una categoría y te avisamos antes de pasarte."
    override val allBudgeted = "Todas tus categorías de gasto tienen ya presupuesto."
    override val removeBudget = "Quitar"
    override val recurringSubtitle = "Recibos y nóminas que se repiten"
    override val newRecurrence = "Nueva recurrente"
    override val editRecurrence = "Editar recurrente"
    override val toConfirm = "Pendientes de confirmar"
    override val toConfirmNote = "No cuentan en tus saldos hasta que las confirmes."
    override val confirm = "Confirmar"
    override val skip = "Saltar"
    override val scheduled = "Programadas"
    override val frequency = "Frecuencia"
    override val nextDate = "Próxima"
    override val ended = "Terminada"
    override val weekly = "Semanal"
    override val monthly = "Mensual"
    override val yearly = "Anual"

    override fun weeklyOn(day: String): String = "Cada semana, el $day"

    override fun monthlyOn(day: Int): String = "Cada mes, el día $day"

    override fun yearlyOn(
        day: Int,
        month: String,
    ): String = "Cada año, el ${dayOf(day, month)}"

    override val startsOn = "Empieza el"
    override val endsOn = "Termina el (opcional)"
    override val stop = "Detener"
    override val stopQuestion = "¿Detener esta recurrente? No se generarán más; las que ya existen se quedan."
    override val yesStop = "Sí, detener"
    override val noRecurrences = "Aún no tienes recurrentes"
    override val noRecurrencesNote = "El alquiler, la nómina o una suscripción: prográmalos una vez."
    override val recurrenceNote = "Los cambios solo afectan a las fechas que aún no se han generado."
    override val paidThisMonth = "Pagadas este mes"
    override val importTitle = "Importar CSV"
    override val importSubtitle = "Sube el extracto de tu banco"
    override val rules = "Reglas de categorización"
    override val stepFile = "1. Archivo"
    override val stepColumns = "2. Columnas"
    override val stepReview = "3. Revisar e importar"
    override val chooseFile = "Elegir archivo"
    override val otherFile = "Elegir otro"
    override val fileNote = "Un CSV de hasta 5.000 filas. El archivo no se guarda."
    override val columnNote = "Se recuerdan para esta cuenta."

    override fun columnName(number: Int): String = "Columna $number"

    override val notChosen = "Sin elegir"
    override val chooseColumns = "Elige qué columnas son la fecha, la descripción y el importe."
    override val origin = "Origen"

    override val duplicated = "Duplicada"
    override val unreadableRow = "Ilegible"
    override val byYou = "Elegida por ti"
    override val noCategory = "Sin categoría"
    override val goesTo = "Va a"
    override val maybeRepeated = "¿Repetida?"
    override val leaveOut = "No importarlas"
    override val notAnExpense = "No cuenta como gasto"
    override val notAnIncome = "No cuenta como ingreso"

    override fun similarOn(date: String): String = "Hay otra igual el $date"

    override fun maybeRepeatedNote(count: Int): String =
        if (count == 1) {
            "Una fila puede ser un movimiento que ya tienes, con otra fecha."
        } else {
            "$count filas pueden ser movimientos que ya tienes, con otra fecha."
        }

    override fun transferTo(account: String): String = "A $account"

    override fun transferFrom(account: String): String = "Desde $account"

    override fun importCounts(
        total: Int,
        duplicated: Int,
        missing: Int,
    ): String = "$total filas · $duplicated duplicadas · $missing sin categoría"

    override val createRules = "Guardar como reglas las categorías que asigne ahora"

    override fun importRows(count: Int): String = "Importar $count transacciones"

    override fun categorizeFirst(count: Int): String =
        if (count == 1) {
            "Elige la categoría que falta para poder importar."
        } else {
            "Elige las $count categorías que faltan para poder importar."
        }

    override fun importDone(count: Int): String = "Se han importado $count transacciones."

    override val importNeedsAccount = "Antes necesitas una cuenta a la que importar."
    override val ruleText = "Si la descripción contiene"
    override val addRule = "Añadir regla"
    override val noRules = "Aún no hay reglas. Se aplican al importar y proponen la categoría de lo que apuntas."
    override val rulesNote = "Si varias encajan, gana la del texto más largo."
    override val changePassword = "Cambiar contraseña"
    override val currentPassword = "Contraseña actual"
    override val newPassword = "Contraseña nueva"
    override val passwordNote = "Al menos 10 caracteres. Se cerrarán tus otras sesiones."
    override val passwordChanged = "Contraseña cambiada"
    override val assistants = "Asistentes (MCP)"
    override val assistantsNote =
        "Con un token, un asistente (Claude, Codex o una IA local) consulta tus datos y, si quieres, los cambia. " +
            "Nunca borra."
    override val newToken = "Nuevo token"
    override val tokenName = "Para qué es"
    override val scope = "Permiso"
    override val scopeRead = "Solo lectura"
    override val scopeWrite = "Lectura y escritura"
    override val issuedOn = "Creado"
    override val revoke = "Revocar"

    override fun revokeQuestion(name: String): String = "¿Revocar «$name»? Dejará de funcionar al momento."

    override val revokeAll = "Revocar todos"
    override val revokeAllQuestion = "¿Revocar todos los tokens? Ningún asistente podrá entrar hasta que crees otro."
    override val yesRevoke = "Sí, revocar"
    override val noTokens = "Aún no hay tokens."
    override val yourToken = "Tu token"
    override val tokenOnce = "Cópialo ahora: no se vuelve a mostrar. Dura 180 días."
    override val copy = "Copiar"
    override val copied = "Copiado"
    override val done = "Hecho"
    override val lastCalls = "Últimas llamadas de asistentes"
    override val noCalls = "Ningún asistente ha usado tus datos."
    override val tool = "Herramienta"
    override val whenCalled = "Cuándo (UTC)"
    override val result = "Resultado"
    override val worked = "Correcta"
    override val createToken = "Crear token"
    override val loadFailed = "No se han podido cargar tus datos"
    override val yourMoney = "Tu dinero"

    override fun inTheMonth(amount: String): String = "$amount en el mes"

    override val oneYear = "1 año"
    override val outlook = "Previsión"
    override val alerts = "Avisos"

    override fun exceededBy(amount: String): String = "se ha pasado en $amount"

    override fun reached(percent: Int): String = "va por el $percent %"

    override fun endOfYear(year: String): String = "A final de $year"

    override fun savingPace(amount: String): String = "Si sigues ahorrando unos $amount al mes. Es una estimación."

    override fun spendingPace(amount: String): String =
        "Si cada mes sigues gastando unos $amount más de lo que ingresas. Es una estimación."

    override fun sameAs(month: String): String = "Igual que en $month"

    override val spentInTotal = "gastados"
    override val incomeAndExpenses = "Ingresos y gastos"
    override val tabGeneral = "General"
    override val tabComparison = "Comparativa"
    override val tabHistory = "Evolución"
    override val tabFunds = "Fondos y órdenes"
    override val tabAccount = "Cuenta"
    override val tabLots = "Compras"
    override val tabOptions = "Opciones"
    override val tabFile = "1. Archivo y columnas"
    override val tabReview = "2. Revisar"
    override val balanceOfYear = "Balance de 12 meses"

    override fun ofLimit(amount: String): String = "de $amount"

    override fun hello(name: String): String = "Hola, $name"

    override val helloNote = "Tres pasos y verás aquí tus finanzas"
    override val stepAccount = "Crea tu primera cuenta"
    override val stepAccountNote = "Con el saldo que tiene hoy."
    override val stepImport = "Trae tus movimientos"
    override val stepImportNote = "Importa el CSV de tu banco o apúntalos a mano."
    override val stepBudget = "Pon un límite a lo que gastas"
    override val stepBudgetNote = "Te avisamos antes de pasarte."
    override val createBudget = "Crear presupuesto"
    override val chartNote = "La gráfica aparece con tu primera cuenta. La previsión, con tres meses cerrados."

    override fun dayOf(
        day: Int,
        month: String,
    ): String = "$day de ${inSentence(month)}"

    override fun dayOfYear(
        day: Int,
        month: String,
        year: String,
    ): String = "${dayOf(day, month)} de $year"

    override val dueToday = "Vence hoy"

    override fun dueOn(day: String): String = "Venció el $day"

    override val icon = "Icono"

    override fun deleteCategoryQuestion(name: String): String = "¿Borrar «$name»?"

    override fun deleteCategoryMoves(count: Int): String =
        "Tiene ${transactionCount(count)}. Elige a qué categoría pasan: no se pierde ninguna."

    override val moveAndDelete = "Mover y borrar"

    override fun nextOn(day: String): String = "Próxima: $day"

    override val ruled = "Por regla"
    override val chooseCategory = "Elige categoría"

    override fun issuedDay(day: String): String = "Creado el $day"

    override fun expiresDay(day: String): String = "Caduca el $day"

    override fun expiredDay(day: String): String = "Caducó el $day"

    override val sample = "Ejemplo"

    override fun shownOf(
        shown: String,
        total: Int,
    ): String = "$shown de $total"

    override val iconNames =
        mapOf(
            "flag" to "Objetivo",
            "savings" to "Ahorro",
            "shield" to "Protección",
            "food" to "Comida",
            "home" to "Casa",
            "leisure" to "Ocio",
            "clothes" to "Ropa",
            "transport" to "Transporte",
            "health" to "Salud",
            "work" to "Trabajo",
            "sport" to "Deporte",
            "energy" to "Energía",
            "screen" to "Pantalla",
            "travel" to "Viaje",
            "gift" to "Regalo",
            "education" to "Libro",
            "car" to "Coche",
            "refund" to "Devolución",
            "other" to "Otro",
        )
    override val waiting = "Por confirmar"
    override val more = "Más"
    override val back = "Volver"
    override val newOne = "Nueva"
    override val newBudgetShort = "Nuevo"

    override fun activeCount(count: Int): String = if (count == 1) "1 activa" else "$count activas"

    override fun categoryCount(count: Int): String = if (count == 1) "1 categoría" else "$count categorías"

    override fun waitingCount(count: Int): String = if (count == 0) "Nada por confirmar" else "$count por confirmar"

    override fun availableIn(month: String): String = "Disponible en $month"

    override fun missingTitle(count: Int): String =
        if (count ==
            1
        ) {
            "Falta una categoría"
        } else {
            "Faltan $count categorías"
        }

    override val theRest = "El resto"
    override val rulesShort = "Reglas"
    override val showPassword = "Mostrar contraseña"
    override val hidePassword = "Ocultar contraseña"
    override val passwordHint = "Al menos 10 caracteres."
    override val openCalendar = "Abrir calendario"
    override val clearSearch = "Borrar búsqueda"

    override fun seeAllOf(count: Int): String = "Ver todo ($count)"

    override val confirmAll = "Confirmar todas"

    override fun confirmAllQuestion(
        count: Int,
        total: String,
    ): String = "Se confirmarán $count transacciones por un total de $total."

    override val issuedToday = "Creado hoy"
    override val undo = "Deshacer"
    override val undone = "Deshecho"
    override val dismiss = "Cerrar aviso"
    override val expenseSaved = "Gasto guardado"
    override val incomeSaved = "Ingreso guardado"
    override val transferSaved = "Traspaso guardado"

    override fun nameConfirmed(name: String): String = "$name confirmada"

    override fun nameSkipped(name: String): String = "$name saltada esta vez"

    override fun nameDeleted(name: String): String = "$name borrada"

    override fun allConfirmed(count: Int): String = if (count == 1) "1 confirmada" else "$count confirmadas"

    override val transferDeleted = "Traspaso borrado"

    override fun byRule(text: String): String = "Por tu regla «$text»"

    override val errorWrongKind = "La categoría no es del mismo tipo que las transacciones."
    override val select = "Seleccionar"
    override val stopSelecting = "Dejar de seleccionar"
    override val selectPage = "Marcar todas las de esta página"
    override val selectNote = "Marca las que quieras cambiar de categoría: solo gastos o solo ingresos."
    override val changeCategory = "Cambiar categoría"

    override fun selectedCount(count: Int): String = if (count == 1) "1 marcada" else "$count marcadas"

    override fun newCategoryOf(count: Int): String =
        if (count ==
            1
        ) {
            "Nueva categoría de 1 transacción"
        } else {
            "Nueva categoría de $count transacciones"
        }

    override fun movedTo(
        count: Int,
        category: String,
    ): String =
        if (count ==
            1
        ) {
            "1 transacción pasa a $category"
        } else {
            "$count transacciones pasan a $category"
        }

    override fun ruleOffer(
        count: Int,
        text: String,
    ): String =
        if (count ==
            1
        ) {
            "Ya tienes 1 transacción con «$text» en otra categoría."
        } else {
            "Ya tienes $count transacciones con «$text» en otra categoría."
        }

    override fun applyRule(category: String): String = "Pasar a $category"

    override fun balanceWithOpening(balance: String): String = "Con ese saldo inicial, hoy tendría $balance."

    override val errorStillPending = "Confírmala antes de pasarla a transferencia."
    override val becomesTransfer = "Al guardar pasa a ser una transferencia: deja de contar como gasto o ingreso."
    override val stopsBeingTransfer = "Al guardar deja de ser una transferencia y cuenta como gasto o ingreso."
    override val alikeTitle = "¿Cambiar también las demás?"
    override val alikeRule = "Usar esa categoría en lo próximo que importe"
    override val changeRules = "Sí, cambiar"
    override val categorySaved = "El cambio que acabas de hacer ya está guardado."

    override fun staleRulesTitle(count: Int): String =
        if (count == 1) "¿Cambiar también la regla?" else "¿Cambiar también las reglas?"

    override fun staleRules(
        rules: List<String>,
        category: String,
    ): String {
        val names = rules.joinToString { "«$it»" }
        return if (rules.size == 1) {
            "Al importar, tu regla $names pone otra categoría. ¿Que ponga $category a partir de ahora?"
        } else {
            "Al importar, tus reglas $names ponen otra categoría. ¿Que pongan $category a partir de ahora?"
        }
    }

    override fun alsoItsRule(rule: String): String = "Cambiar también la regla «$rule» para lo próximo que importe"

    override val leaveThem = "Dejarlas como están"
    override val stopEditing = "Dejar de editar"
    override val createCategoryHere = "+ Nueva categoría"
    override val seeMissing = "Ver solo las que faltan"
    override val seeAllRows = "Ver todas las filas"

    override fun bringMoney(amount: String): String = "Apuntar también una transferencia de $amount desde"

    override val dontBringMoney = "No apuntarlo"
    override val thisYear = "Este año"
    override val twelveMonths = "12 meses"
    override val everything = "Todo"
    override val previousPeriod = "Periodo anterior"
    override val nextPeriod = "Periodo siguiente"
    override val choosePeriod = "Elegir periodo"
    override val betweenDates = "Entre dos fechas"
    override val fromDay = "Desde el día"
    override val toDay = "Hasta el día"
    override val errorDatesOrder = "La fecha final va después de la inicial."
    override val balanceOfPeriod = "Balance del periodo"
    override val twelveMonthsBefore = "los 12 meses anteriores"
    override val periodBefore = "el periodo anterior"
    override val monthlyAverage = "Al mes, de media"
    override val saving = "Ahorro"
    override val nothingToCompare = "Nada con lo que comparar"
    override val nothingToCompareNote = "No tienes gastos ni ingresos anteriores a este periodo."
    override val before = "Antes"
    override val inPeriod = "En el periodo"
    override val noFundsThen = "En esas fechas no tenías fondos."

    override fun wholeYear(year: Int): String = "Todo $year"

    override fun sameDatesOf(year: Int): String = "las mismas fechas de $year"

    override fun inThePeriod(amount: String): String = "$amount en el periodo"

    override fun perMonth(amount: String): String = "$amount al mes"

    override fun spendingAgainst(period: String): String = "Gastos frente a $period"

    override fun beforeIt(amount: String): String = "Antes, $amount"

    override val duplicate = "Duplicar con la fecha de hoy"
    override val searchEverywhere = "Buscar en todos los meses"
    override val split = "Dividir entre varias categorías"
    override val addPart = "Añadir otra categoría"
    override val removePart = "Quitar esta parte"
    override val partOfPurchase = "Dividida"

    override fun restGoesTo(
        amount: String,
        category: String,
    ): String = "El resto, $amount, va a $category."

    override val errorTooMuch = "Las partes suman más que el total."
    override val errorInvalidSplit = "Una compra se divide en dos partes o más."
    override val comparison = "Frente a lo habitual"
    override val average = "Media"
    override val difference = "Diferencia"

    override fun comparisonNote(count: Int): String = "La media es la de los $count meses anteriores."

    override fun averageOf(amount: String): String = "Media: $amount"

    override val goals = "Objetivos"
    override val goalsSubtitle = "Lo que quieres ahorrar, para cuándo y cuánto apartar cada mes."
    override val newGoal = "Nuevo objetivo"
    override val newGoalShort = "Nuevo"
    override val editGoal = "Editar objetivo"
    override val noGoals = "Aún no tienes objetivos"
    override val noGoalsNote = "Pon una cantidad y una fecha, y te decimos cuánto ahorrar cada mes."
    override val goalName = "¿Para qué ahorras?"
    override val goalTarget = "Cuánto quieres reunir"
    override val goalDue = "Para cuándo"
    override val goalSource = "Lo ahorrado"
    override val goalByHand = "Lo apunto yo"
    override val goalSaved = "Ya tienes ahorrado"
    override val goalAccountNote = "Se cuenta todo el saldo de esa cuenta."

    override fun goalMonthly(amount: String): String = "Aparta $amount al mes"

    override val goalReached = "Conseguido"

    override fun goalOverdue(amount: String): String = "La fecha ya pasó y faltan $amount"

    override fun goalUntil(month: String): String = "Para $month"

    override val goalNeedMonthly = "Para ahorrar cada mes"

    override fun goalCount(count: Int): String = if (count == 1) "1 objetivo" else "$count objetivos"

    override val goalDeleted = "Objetivo borrado"
    override val completeGoal = "Completar"
    override val completedGoals = "Completados"
    override val goalCompleted = "Objetivo completado"
    override val reopenGoal = "Reabrir"
    override val goalReopened = "Objetivo reabierto"

    override fun goalCompletedOn(
        day: String,
        saved: String,
        target: String,
    ): String = "Completado el $day · $saved de $target"

    override val errorPastDate = "Esa fecha ya ha pasado."
    override val investments = "Inversiones"
    override val investmentsSubtitle = "Tus fondos, las órdenes que apuntas y lo que valen"
    override val loadPrices = "Cargar valores"
    override val newOrder = "Nueva orden"
    override val newOrderShort = "Orden"
    override val noFunds = "Aún no hay fondos"
    override val noFundsNote = "Crea un fondo y apunta las órdenes que ya se hayan liquidado."
    override val newFund = "Nuevo fondo"
    override val editFund = "Editar fondo"
    override val needInvestmentAccount = "Necesitas una cuenta de inversión"
    override val needInvestmentAccountNote = "Es donde espera el dinero que envías al bróker hasta que lo inviertes."
    override val goToAccounts = "Crear cuenta"
    override val fundsValue = "Valor de tus fondos"
    override val noValue = "Sin valor"
    override val noValueNote = "Carga su valor liquidativo para saber cuánto vale."

    override fun withPriceOf(day: String): String = "Con el valor del $day"

    override fun countedAtCost(count: Int): String =
        "${if (count == 1) "Un fondo sin valor cuenta" else "$count fondos sin valor cuentan"} por su coste"

    override fun unsold(
        gain: String,
        share: String,
    ): String = "$gain ($share) sin vender"

    override fun shareUnsold(share: String): String = "$share sin vender"

    override val whatTheyAreWorth = "Lo que valen"
    override val whatTheyCost = "Lo que te costaron"
    override val waitingMoney = "Dinero en espera"
    override val waitingMoneyNote =
        "En tu cuenta de inversión, sin invertir. Si no coincide con el de tu bróker, falta algo por " +
            "apuntar."
    override val seeAccount = "Ver la cuenta"
    override val seeAccounts = "Ver las cuentas"
    override val funds = "Fondos"
    override val fund = "Fondo"

    override fun fundCount(count: Int): String = if (count == 1) "1 fondo" else "$count fondos"

    override val units = "Participaciones"

    override fun unitsOf(units: String): String = "$units participaciones"

    override fun unitsAt(
        units: String,
        price: String,
    ): String = "$units part. a $price"

    override val orders = "Órdenes"
    override val noOrders = "Aún no hay órdenes"
    override val noOrdersNote = "Apunta tu primera compra cuando ya esté liquidada."
    override val purchase = "Compra"
    override val sale = "Venta"

    override fun paidFrom(account: String): String = "Se paga desde $account"

    override val value = "Valor"

    override fun eachOn(
        price: String,
        day: String,
    ): String = "A $price cada una, $day"

    override fun orderCount(
        buys: Int,
        sales: Int,
    ): String = "${if (buys == 1) "1 compra" else "$buys compras"}, ${if (sales == 1) "1 venta" else "$sales ventas"}"

    override val cost = "Coste"
    override val costNote = "De lo que mantienes"
    override val gain = "Ganancia"
    override val lots = "Lo que tienes, compra a compra"
    override val lotsNote = "Al vender, salen primero las participaciones más antiguas."
    override val noUnits = "No tienes participaciones"
    override val unitsLeft = "Te quedan"
    override val price = "Precio"
    override val worthNow = "Vale ahora"
    override val unitPrice = "Valor liquidativo"
    override val addPrice = "Apuntar uno"
    override val addPriceTitle = "Apuntar valor liquidativo"
    override val editPrice = "Corregir valor liquidativo"
    override val loadCsv = "Cargar CSV"
    override val correct = "Corregir"
    override val noPrices = "Aún no hay valores"
    override val noPricesNote = "Apunta el último, o carga el CSV de la web del fondo."
    override val priceDeleted = "Valor borrado"
    override val isinNote = "12 letras y números. Está en la ficha del fondo."
    override val payingAccount = "Cuenta que lo paga"
    override val payingAccountNote = "Las compras salen de esta cuenta y las ventas vuelven a ella."
    override val changedAccountNote = "Si la cambias, vale para las órdenes nuevas: las de antes siguen en la suya."
    override val editOrder = "Corregir orden"
    override val chargedOn = "Fecha del cargo"
    override val paidOn = "Fecha del abono"
    override val chargedAmount = "Importe cobrado"
    override val paidAmount = "Importe abonado"
    override val priceOfUnit = "Precio por participación"
    override val waitingAfter = "Dinero en espera después"
    override val missingMoney = "En esa cuenta no hay tanto. ¿Falta apuntar un envío de dinero?"
    override val settledNote =
        "Apúntala cuando ya esté liquidada, con el importe exacto. No cuenta como gasto ni como " +
            "ingreso."
    override val saveAnyway = "Guardar igualmente"
    override val deleteOrder = "Borrar orden"
    override val deleteOrderNote =
        "Su dinero vuelve a contar como antes en la cuenta, y las participaciones y la ganancia se " +
            "calculan sin ella."
    override val orderDeleted = "Orden borrada"
    override val loadPricesSubtitle = "El valor liquidativo de un fondo, desde un CSV"
    override val pricesFileNote = "Un CSV con una fecha y un valor por fila. El archivo no se guarda."
    override val choosePriceColumns = "Elige qué columna tiene la fecha y cuál el valor."
    override val priceColumnNote = "Se recuerdan para este fondo."
    override val isinColumnNote = "El archivo trae el ISIN: cada fila va a su fondo."
    override val stepPrices = "3. Revisar y cargar"

    override fun priceCounts(
        total: Int,
        new: Int,
        changed: Int,
        repeated: Int,
        unusable: Int,
    ): String =
        (if (total == 1) "1 fila" else "$total filas") +
            ": $new ${if (new == 1) "nueva" else "nuevas"}, $changed ${if (changed == 1) "cambia" else "cambian"}" +
            " y $repeated ya ${if (repeated == 1) "la" else "las"} tienes" +
            (if (unusable > 0) ". $unusable no se pueden cargar" else "")

    override val whatHappens = "Qué pasa"
    override val newPrice = "Nuevo"
    override val changedPrice = "Cambia"
    override val repeatedPrice = "Repetido"
    override val unknownFund = "Fondo desconocido"

    override fun wasBefore(price: String): String = "Antes era $price"

    override fun loadCount(count: Int): String = if (count == 1) "Cargar 1 valor" else "Cargar $count valores"

    override val nothingToLoad = "Nada que cargar"

    override fun pricesLoaded(count: Int): String = if (count == 1) "1 valor cargado" else "$count valores cargados"

    override val inAccounts = "En cuentas"
    override val inBalance = "Saldo"
    override val inFunds = "En fondos"
    override val unsoldGain = "Ganancia sin vender"
    override val forecastFundsNote = "La previsión cuenta los fondos por lo que te costaron."

    override fun percentOf(number: String): String = "$number %"

    override val errorIsin = "Ese ISIN no es válido. Revisa que no falte ni sobre nada."
    override val errorIsinTaken = "Ya tienes un fondo con ese ISIN."
    override val errorNotInEuros = "De momento solo hay fondos en euros, y tu moneda es otra."
    override val errorUnits = "Escribe un número mayor que cero, como 12,4200."
    override val errorPrice = "Escribe un valor mayor que cero, como 16,123."
    override val errorFutureDate = "Ese día aún no ha llegado."
    override val errorNotEnoughUnits = "No había tantas participaciones ese día, en esta venta o en otra posterior."
    override val errorOrderRepeated =
        "Ya hay una orden igual: misma fecha, importe y participaciones. Si son dos, guárdala " +
            "igualmente."

    override val see = "Ver"
    override val sales = "Ventas"

    override fun salesOf(year: Int): String = "Ventas $year"

    override val salesSubtitle = "Lo ganado al vender, con las compras de las que sale cada venta"

    override fun noSales(year: Int): String = "Sin ventas en $year"

    override val noSalesNote = "Aquí verás lo que ganaste con cada venta de ese año."

    override fun gainedIn(count: Int): String = if (count == 1) "Ganado en 1 venta" else "Ganado en $count ventas"

    override val proceeds = "Cobrado"
    override val boughtOn = "Comprado el"

    override fun boughtDay(day: String): String = "Comprado el $day"

    override fun moneyCameOn(day: String): String = "Abonada el $day"

    override val salesNote =
        "Cada venta cuenta en el año en que se ejecutó; si no apuntaste esa fecha, en el del abono. " +
            "Compáralo con el informe fiscal de tu bróker antes de declararlo."
    override val previousYear = "Año anterior"
    override val nextYear = "Año siguiente"
    override val executedOn = "Ejecutada el (opcional)"
    override val executedNote =
        "El día del valor que te aplicaron. Es el que cuenta en Ventas; si lo dejas vacío, vale el del " +
            "cargo o abono."
    override val errorExecutedAfterSettled = "No puede ser después del cargo o abono."

    override val budgetOver = "Te has pasado"
    override val budgetSpent = "Límite justo"
    override val budgetNear = "Casi al límite"
    override val budgetGood = "Vas bien"

    override val dayNames = listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo")

    override fun inSentence(monthName: String): String = monthName.lowercase()

    override fun percent(value: Int): String = "$value %"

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

    override val assistant = "Asistente"
    override val connectClaudeCode = "Para conectar Claude Code, pega esto en una terminal:"
    override val connectClaudeDesktop =
        "Para conectar Claude Desktop, añade esto a su fichero claude_desktop_config.json. Necesita tener " +
            "Node.js instalado; Claude Code y Codex no."
    override val connectCodex =
        "Para conectar Codex, añade esto al final de .codex\\config.toml, en tu carpeta de usuario, y vuelve " +
            "a abrirlo:"
    override val connectOpen = "Budget Buddy tiene que estar abierta, aunque sea solo junto al reloj."
    override val backups = "Copias de seguridad"
    override val backupsNote =
        "Se hace una al día y otra antes de cada actualización. Tienen los datos de todos los usuarios de " +
            "este ordenador. Si la carpeta está en otro disco o en la nube, también te sirven si se " +
            "rompe el ordenador."
    override val noBackups = "Aún no hay copias."
    override val backupFolderMissing = "No se encuentra la carpeta de las copias. Conecta el disco o elige otra."

    override fun backupFolder(path: String): String = "Carpeta: $path"

    override fun allBackups(count: Int): String = "Ver las $count"

    override val backupDaily = "Diaria"
    override val backupManual = "Hecha a mano"
    override val backupBeforeUpdate = "Antes de actualizar"
    override val backupBeforeRestore = "Antes de restaurar"
    override val backUpNow = "Hacer una copia ahora"
    override val backedUp = "Copia hecha"
    override val changeFolder = "Cambiar la carpeta"
    override val restoreFile = "Restaurar desde un archivo"

    override fun restoreQuestion(name: String): String =
        "Se sustituirán los datos de todos los usuarios por los de «$name». Antes se guarda una copia de lo " +
            "que hay ahora, y tendrás que volver a entrar. Los asistentes necesitarán un token nuevo."

    override val yesRestore = "Sí, restaurar"
    override val restored = "Datos recuperados. Entra con el correo y la contraseña que tenías en esa copia."
    override val errorBackup = "No se ha podido completar. Tus datos siguen como estaban."
    override val errorBackupPassword =
        "Esa no es la contraseña de esta copia, o el archivo está dañado. Tus datos siguen como " +
            "estaban."
    override val encryptBackups =
        "Cifrar las copias"
    override val backupPassword =
        "Contraseña de las copias"
    override val repeatPassword =
        "Repite la contraseña"
    override val errorRepeatPassword =
        "Las dos contraseñas no coinciden."
    override val encryptNote =
        "Este ordenador la recuerda. En otro, o si borras los datos de la app, tendrás que " +
            "escribirla para restaurar. Si la olvidas, nadie podrá abrir esas copias. Las que ya tienes " +
            "siguen como están."
    override val changeBackupPassword =
        "Cambiar la contraseña de las copias"
    override val stopEncrypting =
        "Dejar de cifrar"
    override val stopEncryptingQuestion =
        "Las copias nuevas se podrán abrir sin contraseña. Las que ya están cifradas la seguirán " +
            "necesitando, también en este ordenador."
    override val encrypted =
        "cifrada"
    override val backupsEncrypted =
        "Las copias nuevas se cifran con tu contraseña."
    override val startWithComputer = "Abrir al encender el ordenador"
    override val no = "No"
    override val yesHidden = "Sí, junto al reloj"

    override fun installedVersion(version: String): String = "Versión $version"

    override val starting = "Preparando tus datos…"

    override fun startFailed(logs: String): String = "No se han podido abrir tus datos. Los detalles están en $logs"

    override fun portTaken(port: Int): String =
        "Otro programa está usando el puerto $port, que Budget Buddy necesita. Ciérralo y vuelve a intentarlo."

    override val recover = "Recuperar la última copia"
    override val recoverNote =
        "Si sigue sin abrirse, puedes volver a la última copia. Los datos actuales no se borran: se apartan " +
            "en otra carpeta."
    override val trayOpen = "Abrir Budget Buddy"
    override val trayAdd = "Añadir movimiento"
    override val trayBackUp = "Hacer copia ahora"
    override val trayQuit = "Salir"

    override fun trayWorks(last: String?): String =
        if (last == null) "Funcionando · aún sin copias" else "Funcionando · última copia $last"

    override fun today(hour: String): String = "hoy $hour"

    override val trayDown = "Tus datos no responden"
    override val trayDownNote = "Tus datos han dejado de responder. Se están volviendo a abrir."
    override val trayBack = "Tus datos vuelven a funcionar. Si algo no se guardó, repítelo."
    override val trayStillOpen = "Sigue abierta aquí, junto al reloj, para tus asistentes y las copias."

    override val tabAbout = "Sobre ti"
    override val aboutNote = "Todo es opcional. Sirve para que un asistente te aconseje sin tener que adivinar."
    override val peopleAtHome = "Personas en casa"
    override val dependents = "Dependen de ti"
    override val housing = "Vivienda"
    override val work = "Trabajo"
    override val notSaid = "Sin decir"
    override val debtTotal = "Deudas en total"
    override val debtMonthly = "Pagas al mes"
    override val debtInterest = "Interés (%)"
    override val cushionWanted = "Colchón, en meses"
    override val aboutFreeNote = "Algo más que deba saber"
    override val aboutFreeHint = "Por ejemplo: el gimnasio no lo quiero dejar"
    override val shareAbout = "Compartirlo con mis asistentes"
    override val shareAboutNote = "Si tu asistente funciona por internet, estos datos le llegan a su empresa."
    override val yourFigures = "Lo que dicen tus números"
    override val usualIncome = "Ingresos al mes"
    override val usualExpense = "Gastos al mes"
    override val usualSaving = "Ahorro al mes"
    override val repeatsMonthly = "Se repite cada mes"
    override val availableNow = "Disponible en cuentas"
    override val cushionNow = "Te duraría"
    override val noFigures = "Aún no hay transacciones con las que calcular."
    override val tabScheduled = "Programadas"
    override val aiWarning =
        "Tu proveedor de IA puede ver, guardar o usar los datos que consulte tu asistente. Budget Buddy no " +
            "controla qué hace con ellos: úsalo con cuidado y bajo tu responsabilidad."
    override val toReview = "A revisar"
    override val toReviewNote = "Gastos del último año que quizá te puedas ahorrar. Son sospechas: tú decides."
    override val nothingToReview = "Nada que revisar"
    override val nothingToReviewNote =
        "Aquí salen suscripciones, subidas de precio, comisiones y posibles cobros repetidos."
    override val scopeAdvice = "Solo consejos"
    override val scopePropose = "Propone y tú apruebas"
    override val scopeAdviceNote =
        "Unas pocas herramientas con las cuentas ya hechas. No puede cambiar nada. Lo mejor " +
            "para una IA local."
    override val scopeReadNote = "Consulta todos tus movimientos. No puede cambiar nada."
    override val scopeProposeNote = "Consulta todo. Lo que quiera cambiar espera aquí a que lo apruebes."
    override val scopeWriteNote = "Consulta y cambia tus datos sin preguntarte en la app. Nunca borra."
    override val connectLmStudio =
        "En LM Studio, abre mcp.json y añade esto. Si ya tienes otros servidores, copia solo " +
            "la parte de budget-buddy. En ese chat, apaga las herramientas que abren páginas web: " +
            "un texto malicioso podría usarlas para sacar tus datos."
    override val proposals = "Propuestas por aprobar"
    override val proposalsNote = "Nada de esto se ha cambiado todavía."
    override val approve = "Aprobar"
    override val discard = "Descartar"
    override val proposalApproved = "Cambio aprobado"
    override val proposalDiscarded = "Propuesta descartada"
    override val errorAbout = "Revisa los números: alguno no puede ser. La nota admite hasta 500 caracteres."
    override val errorTooManyProposals = "Hay demasiadas propuestas esperando."
    override val housingNames =
        mapOf(
            "rent" to "Alquiler",
            "mortgage" to "Hipoteca",
            "owned" to "Pagada",
            "with_others" to "Con familia u otros",
        )
    override val workNames =
        mapOf(
            "permanent" to "Fijo",
            "temporary" to "Temporal",
            "self_employed" to "Por cuenta propia",
            "student" to "Estudio",
            "unemployed" to "En paro",
            "retired" to "Jubilación",
        )
    override val toolNames =
        mapOf(
            "record_expense" to "Apuntar un gasto",
            "record_income" to "Apuntar un ingreso",
            "categorize_transaction" to "Cambiar de categoría",
            "categorize_transactions" to "Cambiar varias de categoría",
            "mark_recurring_paid" to "Confirmar un pago pendiente",
            "convert_transaction" to "Convertir un movimiento",
            "create_transfer" to "Apuntar una transferencia",
            "update_transfer" to "Cambiar una transferencia",
            "create_category" to "Crear una categoría",
            "create_rule" to "Crear una regla",
            "set_opening_balance" to "Cambiar el saldo inicial",
            "propose_about_user" to "Cambiar «Sobre ti»",
        )
    override val argumentNames =
        mapOf(
            "amountMinor" to "Importe",
            "account" to "Cuenta",
            "fromAccount" to "Desde",
            "toAccount" to "A",
            "otherAccount" to "Otra cuenta",
            "category" to "Categoría",
            "description" to "Descripción",
            "date" to "Fecha",
            "name" to "Nombre",
            "kind" to "Tipo",
            "to" to "Convertir en",
            "text" to "Texto",
            "applyToExisting" to "Aplicar a las que ya hay",
            "color" to "Color",
            "icon" to "Icono",
            "people" to "Personas en casa",
            "dependents" to "Dependen de ti",
            "housing" to "Vivienda",
            "work" to "Trabajo",
            "debtMinor" to "Deudas en total",
            "debtMonthlyMinor" to "Pagas al mes",
            "cushionMonths" to "Colchón, en meses",
        )
    override val valueNames =
        mapOf(
            "expense" to "Gasto",
            "income" to "Ingreso",
            "transfer" to "Transferencia",
            "true" to "Sí",
            "false" to "No",
        )

    override fun averageOf(
        from: String,
        to: String,
    ): String = "Media de $from a $to"

    override fun monthsLong(months: String): String = "$months meses"

    override fun everyMonth(amount: String): String = "Cada mes $amount"

    override fun priceRose(
        before: String,
        now: String,
    ): String = "Ha subido de $before a $now al mes"

    override fun bankFee(times: Int): String =
        if (times == 1) "Comisión · 1 vez este año" else "Comisión · $times veces este año"

    override fun maybeTwice(day: String): String = "¿Cobrado dos veces? · $day"

    override fun inAYear(amount: String): String = "$amount al año"

    override fun proposalsWaiting(count: Int): String =
        if (count == 1) "1 propuesta de tu asistente" else "$count propuestas de tu asistente"

    override fun proposedBy(
        name: String,
        day: String,
    ): String = "$name · $day"
}
