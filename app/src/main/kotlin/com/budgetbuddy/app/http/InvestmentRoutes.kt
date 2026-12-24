package com.budgetbuddy.app.http

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.YearMonth
import java.util.Base64

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.util.getOrFail

import com.budgetbuddy.api.CreatedDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.FundDto
import com.budgetbuddy.api.FundRequest
import com.budgetbuddy.api.LoadPricesRequest
import com.budgetbuddy.api.LotDto
import com.budgetbuddy.api.OrderDto
import com.budgetbuddy.api.OrderRequest
import com.budgetbuddy.api.PortfolioDto
import com.budgetbuddy.api.PortfolioPointDto
import com.budgetbuddy.api.PriceDto
import com.budgetbuddy.api.PriceRowDto
import com.budgetbuddy.api.PricesFileRequest
import com.budgetbuddy.api.PricesPreviewDto
import com.budgetbuddy.api.SaleDto
import com.budgetbuddy.api.SoldLotDto
import com.budgetbuddy.app.Backend
import com.budgetbuddy.app.csv.PriceFile
import com.budgetbuddy.app.csv.PriceLine
import com.budgetbuddy.investments.application.command.ChangeFundCommand
import com.budgetbuddy.investments.application.command.CorrectOrderCommand
import com.budgetbuddy.investments.application.command.CreateFundCommand
import com.budgetbuddy.investments.application.command.DeleteOrderCommand
import com.budgetbuddy.investments.application.command.DeletePriceCommand
import com.budgetbuddy.investments.application.command.LoadPricesCommand
import com.budgetbuddy.investments.application.command.RecordOrderCommand
import com.budgetbuddy.investments.application.query.FundPosition
import com.budgetbuddy.investments.application.query.GetPortfolioHistoryQuery
import com.budgetbuddy.investments.application.query.GetPortfolioQuery
import com.budgetbuddy.investments.application.query.ListPricesQuery
import com.budgetbuddy.investments.application.query.ReviewPricesQuery
import com.budgetbuddy.investments.domain.aggregate.FundError
import com.budgetbuddy.investments.domain.entity.FundOrder
import com.budgetbuddy.investments.domain.policy.valueMinor
import com.budgetbuddy.investments.events.DatedPrice
import com.budgetbuddy.investments.events.FundDetails
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.UnitPrice
import com.budgetbuddy.investments.events.Units
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse

fun Route.fundRoutes(backend: Backend) {
    get("/funds") {
        call.respond(PortfolioDto(backend.funds(call.userId), backend.portfolioHistory(call.userId)))
    }
    post("/funds") {
        val id = FundId()
        backend.commandBus
            .dispatch(CreateFundCommand(id, call.userId, call.fundDetails(), call.baseCurrency(backend)))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
    }
    put("/funds/{id}") {
        backend.commandBus
            .dispatch(ChangeFundCommand(FundId(call.id), call.userId, call.fundDetails()))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    post("/funds/{id}/orders") {
        val id = OrderId()
        val request = call.receive<OrderRequest>()
        val details = request.toDetails(call, backend)
        backend.commandBus
            .dispatch(RecordOrderCommand(id, FundId(call.id), call.userId, details, request.evenIfRepeated))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
    }
    put("/funds/{id}/orders/{orderId}") {
        val details = call.receive<OrderRequest>().toDetails(call, backend)
        backend.commandBus
            .dispatch(CorrectOrderCommand(call.orderId, FundId(call.id), call.userId, details))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    delete("/funds/{id}/orders/{orderId}") {
        backend.commandBus
            .dispatch(DeleteOrderCommand(call.orderId, FundId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

fun Route.priceRoutes(backend: Backend) {
    get("/funds/{id}/prices") {
        val prices = backend.queryBus.ask(ListPricesQuery(call.userId, FundId(call.id)))
        call.respond(prices.map { PriceDto(it.date.toString(), it.price.value.plain()) })
    }
    post("/funds/{id}/prices") {
        val request = call.receive<PriceDto>()
        val price = DatedPrice(parseDate(request.date), UnitPrice(parseDecimal("price", request.price)))
        backend.load(call.userId, mapOf(FundId(call.id) to listOf(price)))
        call.respond(HttpStatusCode.NoContent)
    }
    delete("/funds/{id}/prices/{date}") {
        val date = parseDate(call.parameters.getOrFail("date"))
        backend.commandBus
            .dispatch(DeletePriceCommand(FundId(call.id), call.userId, date))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    post("/prices/preview") {
        call.respond(backend.previewPrices(call.userId, call.receive<PricesFileRequest>()))
    }
    post("/prices") {
        val prices = call.receive<LoadPricesRequest>().prices
        checkSize(prices.size)
        backend.load(
            call.userId,
            prices.groupBy({ FundId(it.fundId) }) {
                DatedPrice(parseDate(it.date), UnitPrice(parseDecimal("price", it.price)))
            },
        )
        call.respond(HttpStatusCode.NoContent)
    }
}

private suspend fun Backend.load(
    userId: UserId,
    prices: Map<FundId, List<DatedPrice>>,
) = commandBus.dispatch(LoadPricesCommand(userId, prices)).getOrElse { throw it.toApiError() }

internal suspend fun Backend.funds(userId: UserId): List<FundDto> =
    queryBus.ask(GetPortfolioQuery(userId)).map { it.toDto() }

/** From the month of the first order, up to a year. */
private suspend fun Backend.portfolioHistory(userId: UserId): List<PortfolioPointDto> {
    val first = queryBus.ask(GetPortfolioQuery(userId)).flatMap { it.orders }.minOfOrNull { it.details.date }
    val now = YearMonth.now(clock)
    val from = maxOf(YearMonth.from(first ?: return emptyList()), now.minusMonths(MONTHS - 1))
    return queryBus.ask(GetPortfolioHistoryQuery(userId, from, now)).map {
        PortfolioPointDto(it.day.toString(), it.valueMinor, it.costMinor)
    }
}

private fun FundPosition.toDto(): FundDto {
    val boughtAt = orders.associate { it.orderId to it.price }
    return FundDto(
        fund.fundId.value,
        fund.details.name,
        fund.details.isin,
        fund.details.accountId.value,
        position.units.plain(),
        position.costMinor,
        valueMinor,
        lastPrice?.price?.value?.plain(),
        lastPrice?.date?.toString(),
        position.lots.map { lot ->
            LotDto(
                lot.boughtOn.toString(),
                lot.units.plain(),
                boughtAt.getValue(lot.orderId),
                lot.costMinor,
                lastPrice?.price?.valueMinor(lot.units),
            )
        },
        orders.map { order ->
            val details = order.details
            OrderDto(
                order.orderId.value,
                details.side.apiName,
                details.date.toString(),
                details.amount.amountMinor,
                details.units.value.plain(),
                order.price,
                details.executedOn?.toString(),
            )
        },
        position.sales.map { sale ->
            SaleDto(
                sale.orderId.value,
                sale.soldOn.toString(),
                orders
                    .first { it.orderId == sale.orderId }
                    .details.date
                    .toString(),
                sale.lots.map {
                    SoldLotDto(it.boughtOn.toString(), it.units.plain(), it.costMinor, it.proceedsMinor)
                },
            )
        },
    )
}

/** What each unit cost or was sold for. It is only shown, so it does not need all its decimals. */
private val FundOrder.price: String
    get() =
        BigDecimal
            .valueOf(details.amount.amountMinor, 2)
            .divide(details.units.value, PRICE_DECIMALS, RoundingMode.HALF_UP)
            .toPlainString()

/** Without zeros at the end. */
private fun BigDecimal.plain(): String = if (signum() == 0) "0" else stripTrailingZeros().toPlainString()

private val ApplicationCall.orderId get() = OrderId(parameters.getOrFail("orderId"))

private suspend fun ApplicationCall.fundDetails(): FundDetails {
    val request = receive<FundRequest>()
    if (request.accountId.isBlank()) throw FundError.AccountNotFound.toApiError()
    return FundDetails(request.name, request.isin, AccountId(request.accountId))
}

private suspend fun OrderRequest.toDetails(
    call: ApplicationCall,
    backend: Backend,
) = OrderDetails(
    parseEnum("side", side),
    parseDate(date),
    Money(amountMinor, call.baseCurrency(backend)),
    Units(parseDecimal("units", units)),
    executedOn?.let(::parseDate),
)

private suspend fun Backend.previewPrices(
    userId: UserId,
    request: PricesFileRequest,
): PricesPreviewDto {
    val bytes =
        try {
            Base64.getDecoder().decode(request.contentBase64)
        } catch (_: IllegalArgumentException) {
            throw unreadablePrices()
        }
    val file = PriceFile.read(bytes) ?: throw unreadablePrices()
    checkSize(file.rows.size)
    if (listOfNotNull(request.dateColumn, request.priceColumn).any { it !in file.header.indices }) {
        throw invalidRequest("There is no such column")
    }
    val columns = file.columns(request.dateColumn, request.priceColumn)
    val funds = queryBus.ask(GetPortfolioQuery(userId)).associate { it.fund.details.isin to it.fund.fundId }
    val chosen = funds.values.firstOrNull { it.value == request.fundId }
    val lines = file.lines(columns)
    val found = lines.map { line -> if (line.isin == null) chosen else funds[line.isin] }
    val readable = lines.zip(found).mapNotNull { (line, fund) -> fund?.let { line.priceOf(it) } }
    val reviews = queryBus.ask(ReviewPricesQuery(userId, readable)).iterator()
    return PricesPreviewDto(
        file.header,
        columns.date,
        columns.price,
        columns.isin,
        lines.zip(found) { line, fund ->
            val row =
                PriceRowDto(
                    if (line.isReadable) "unknown_fund" else "unreadable",
                    fund?.value,
                    line.isin,
                    line.date?.toString(),
                    line.price?.plain(),
                )
            if (fund == null || !line.isReadable) return@zip row
            val review = reviews.next()
            row.copy(status = review.status.apiName, previous = review.previous?.value?.plain())
        },
    )
}

private fun PriceLine.priceOf(fund: FundId): Pair<FundId, DatedPrice>? {
    return fund to DatedPrice(date ?: return null, UnitPrice(price ?: return null))
}

private fun unreadablePrices() = unprocessable(ErrorCodes.UNREADABLE_FILE, "The file is not a CSV with a table")

private fun checkSize(rows: Int) {
    if (rows > MAX_PRICES) throw unprocessable(ErrorCodes.TOO_MANY_ROWS, "Up to $MAX_PRICES rows at a time")
}

private fun FundError.toApiError(): ApiError =
    when (this) {
        FundError.NotFound -> {
            notFound("Fund")
        }

        FundError.OrderNotFound -> {
            notFound("Order")
        }

        FundError.PriceNotFound -> {
            notFound("Price")
        }

        FundError.AlreadyExists -> {
            conflict("It already exists")
        }

        FundError.InvalidName -> {
            unprocessable(ErrorCodes.INVALID_NAME, "The name needs 1 to 80 characters")
        }

        FundError.InvalidIsin -> {
            unprocessable(ErrorCodes.INVALID_ISIN, "The ISIN is not valid")
        }

        FundError.IsinTaken -> {
            conflict("There is a fund with that ISIN", ErrorCodes.ISIN_TAKEN)
        }

        FundError.AccountNotFound -> {
            unprocessable(ErrorCodes.ACCOUNT_NOT_FOUND, "Investment account not found")
        }

        FundError.AccountArchived -> {
            conflict("The account is archived", ErrorCodes.ACCOUNT_ARCHIVED)
        }

        FundError.NotInEuros -> {
            unprocessable(ErrorCodes.NOT_IN_EUROS, "Funds need the euro as base currency")
        }

        FundError.InvalidAmount -> {
            unprocessable(ErrorCodes.INVALID_AMOUNT, "The amount must be positive")
        }

        FundError.InvalidUnits -> {
            unprocessable(ErrorCodes.INVALID_UNITS, "The units must be positive")
        }

        FundError.InvalidPrice -> {
            unprocessable(ErrorCodes.INVALID_PRICE, "The price must be positive")
        }

        FundError.FutureDate -> {
            unprocessable(ErrorCodes.FUTURE_DATE, "The day has not come yet")
        }

        FundError.ExecutedAfterSettled -> {
            unprocessable(ErrorCodes.EXECUTED_AFTER_SETTLED, "It cannot be executed after the day it was charged")
        }

        FundError.NotEnoughUnits -> {
            conflict("There were not enough units that day", ErrorCodes.NOT_ENOUGH_UNITS)
        }

        FundError.OrderRepeated -> {
            conflict("There is an order just like it", ErrorCodes.ORDER_REPEATED)
        }
    }

private const val MONTHS = 12L
private const val PRICE_DECIMALS = 4
private const val MAX_PRICES = 10_000
