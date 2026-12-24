package com.budgetbuddy.app.http

import java.util.Base64

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put

import com.budgetbuddy.api.CreatedDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.ImportRequest
import com.budgetbuddy.api.ImportRowDto
import com.budgetbuddy.api.RuleCategoryRequest
import com.budgetbuddy.api.RuleDto
import com.budgetbuddy.api.RuleMatchesDto
import com.budgetbuddy.api.RuleRequest
import com.budgetbuddy.api.StatementPreviewDto
import com.budgetbuddy.api.StatementRequest
import com.budgetbuddy.api.StatementRowDto
import com.budgetbuddy.app.Backend
import com.budgetbuddy.app.csv.BankStatement
import com.budgetbuddy.app.csv.DateOrder
import com.budgetbuddy.app.csv.MovementCsv
import com.budgetbuddy.app.csv.StatementColumns
import com.budgetbuddy.ledger.application.command.ApplyRuleCommand
import com.budgetbuddy.ledger.application.command.ChangeRuleCategoryCommand
import com.budgetbuddy.ledger.application.command.CreateRuleCommand
import com.budgetbuddy.ledger.application.command.DeleteRuleCommand
import com.budgetbuddy.ledger.application.command.ImportTarget
import com.budgetbuddy.ledger.application.command.ImportTransactionsCommand
import com.budgetbuddy.ledger.application.command.ImportedLine
import com.budgetbuddy.ledger.application.query.CountRuleMatchesQuery
import com.budgetbuddy.ledger.application.query.ExportMovementsQuery
import com.budgetbuddy.ledger.application.query.ListRulesQuery
import com.budgetbuddy.ledger.application.query.ReviewStatementQuery
import com.budgetbuddy.ledger.application.query.StatementRow
import com.budgetbuddy.ledger.domain.aggregate.CategorizationRuleError
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.StatementLine
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.getOrElse

fun Route.ruleRoutes(backend: Backend) {
    get("/rules") {
        call.respond(
            backend.queryBus.ask(ListRulesQuery(call.userId)).map {
                RuleDto(it.ruleId.value, it.text, it.categoryId.value)
            },
        )
    }
    post("/rules") {
        val request = call.receive<RuleRequest>()
        if (request.categoryId.isBlank()) throw CategorizationRuleError.CategoryNotFound.toApiError()
        val id = CategorizationRuleId()
        backend.commandBus
            .dispatch(CreateRuleCommand(id, call.userId, request.text, CategoryId(request.categoryId)))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
    }
    put("/rules/{id}/category") {
        val request = call.receive<RuleCategoryRequest>()
        if (request.categoryId.isBlank()) throw CategorizationRuleError.CategoryNotFound.toApiError()
        val rule = CategorizationRuleId(call.id)
        backend.commandBus
            .dispatch(ChangeRuleCategoryCommand(rule, call.userId, CategoryId(request.categoryId)))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    get("/rules/{id}/matches") {
        val query = CountRuleMatchesQuery(call.userId, CategorizationRuleId(call.id))
        call.respond(RuleMatchesDto(backend.queryBus.ask(query)))
    }
    post("/rules/{id}/apply") {
        backend.commandBus
            .dispatch(ApplyRuleCommand(CategorizationRuleId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    delete("/rules/{id}") {
        backend.commandBus
            .dispatch(DeleteRuleCommand(CategorizationRuleId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

fun Route.importRoutes(backend: Backend) {
    post("/imports/preview") {
        call.respond(call.preview(backend, call.receive<StatementRequest>()))
    }
    post("/imports") {
        val request = call.receive<ImportRequest>()
        checkSize(request.rows.size)
        if (request.accountId.isBlank()) throw TransactionError.AccountNotFound.toApiError()
        val lines = request.rows.map { it.toLine(AccountId(request.accountId)) }
        backend.commandBus
            .dispatch(ImportTransactionsCommand(call.userId, call.baseCurrency(backend), lines))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

private fun ImportRowDto.toLine(accountId: AccountId): ImportedLine {
    val category = categoryId?.takeIf { it.isNotBlank() }
    val account = transferAccountId?.takeIf { it.isNotBlank() }
    val target =
        when {
            category != null && account != null -> throw invalidRequest("A row has a category or an account, not both")
            account != null -> ImportTarget.Transferred(TransferId(), AccountId(account))
            category != null -> ImportTarget.Categorized(TransactionId(), CategoryId(category))
            else -> throw TransactionError.CategoryNotFound.toApiError()
        }
    if (occurrence < 1) throw invalidRequest("The occurrence starts at 1")
    val line = StatementLine(accountId, parseDate(date), amountMinor, description.trim())
    return ImportedLine(line, target, occurrence, repeated)
}

fun Route.exportRoutes(backend: Backend) {
    get("/transactions/export") {
        val page = backend.queryBus.ask(ExportMovementsQuery(call.userId, call.movementFilter()))
        call.response.header(HttpHeaders.ContentDisposition, "attachment; filename=\"transactions.csv\"")
        call.respondText(MovementCsv.write(page, call.baseCurrency(backend)), ContentType.Text.CSV)
    }
}

private suspend fun ApplicationCall.preview(
    backend: Backend,
    request: StatementRequest,
): StatementPreviewDto {
    val bytes =
        try {
            Base64.getDecoder().decode(request.contentBase64)
        } catch (_: IllegalArgumentException) {
            throw unreadable()
        }
    val statement = BankStatement.read(bytes) ?: throw unreadable()
    checkSize(statement.rows.size)
    val chosen = StatementColumns(request.dateColumn, request.descriptionColumn, request.amountColumn)
    if (listOfNotNull(chosen.date, chosen.description, chosen.amount).any { it !in statement.header.indices }) {
        throw invalidRequest("There is no such column")
    }
    val columns = statement.columns(chosen)
    val order =
        request.dateFormat?.let { name ->
            DateOrder.entries.firstOrNull { it.apiName == name } ?: throw invalidRequest("Unknown date format")
        } ?: columns.date?.let(statement::dateOrder) ?: DateOrder.DAY_FIRST
    return StatementPreviewDto(
        statement.header,
        columns.date,
        columns.description,
        columns.amount,
        order.apiName,
        rows(backend, request.accountId, statement, columns, order),
    )
}

private suspend fun ApplicationCall.rows(
    backend: Backend,
    accountId: String,
    statement: BankStatement,
    columns: StatementColumns,
    order: DateOrder,
): List<StatementRowDto> {
    val dateColumn = columns.date ?: return emptyList()
    val descriptionColumn = columns.description ?: return emptyList()
    val amountColumn = columns.amount ?: return emptyList()
    val rows =
        statement.rows.map {
            StatementRowDto(
                BankStatement.readDate(it[dateColumn], order)?.toString(),
                it[descriptionColumn].take(MAX_DESCRIPTION),
                BankStatement.readAmount(it[amountColumn])?.takeIf { minor -> minor != 0L },
            )
        }
    val readable = rows.filter { it.isReadable }
    val reviewed =
        accountId
            .takeIf { it.isNotBlank() }
            ?.let { id ->
                val lines = readable.map { StatementRow(parseDate(it.date!!), it.amountMinor!!, it.description) }
                backend.queryBus.ask(ReviewStatementQuery(userId, AccountId(id), lines))
            } ?: throw TransactionError.AccountNotFound.toApiError()
    val reviews = reviewed.iterator()
    return rows.map { row ->
        if (!row.isReadable) return@map row
        val review = reviews.next()
        row.copy(
            duplicated = review.isDuplicated,
            ruleText = review.rule?.text,
            categoryId = review.rule?.categoryId?.value,
            occurrence = review.occurrence,
            similarOn = review.similarOn?.toString(),
        )
    }
}

private val StatementRowDto.isReadable get() = date != null && amountMinor != null

private fun unreadable() = unprocessable(ErrorCodes.UNREADABLE_FILE, "The file is not a CSV with a table")

private fun checkSize(rows: Int) {
    if (rows > MAX_ROWS) throw unprocessable(ErrorCodes.TOO_MANY_ROWS, "Up to $MAX_ROWS rows at a time")
}

internal fun CategorizationRuleError.toApiError(): ApiError =
    when (this) {
        CategorizationRuleError.NotFound -> {
            notFound("Rule")
        }

        CategorizationRuleError.AlreadyExists -> {
            conflict("The rule already exists")
        }

        CategorizationRuleError.InvalidText -> {
            unprocessable(ErrorCodes.INVALID_RULE_TEXT, "The text needs 2 to 80 characters")
        }

        CategorizationRuleError.DuplicatedText -> {
            conflict("There is a rule with that text", ErrorCodes.RULE_TEXT_TAKEN)
        }

        CategorizationRuleError.CategoryNotFound -> {
            unprocessable(ErrorCodes.CATEGORY_NOT_FOUND, "Category not found")
        }
    }

private const val MAX_ROWS = 5_000
private const val MAX_DESCRIPTION = 200
