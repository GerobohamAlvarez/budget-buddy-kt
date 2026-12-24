package com.budgetbuddy.investments.domain.aggregate

import java.math.BigDecimal
import java.time.LocalDate

import com.budgetbuddy.investments.domain.entity.FundOrder
import com.budgetbuddy.investments.domain.policy.Isin
import com.budgetbuddy.investments.domain.policy.Position
import com.budgetbuddy.investments.events.DatedPrice
import com.budgetbuddy.investments.events.FundChanged
import com.budgetbuddy.investments.events.FundCreated
import com.budgetbuddy.investments.events.FundDetails
import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderCorrected
import com.budgetbuddy.investments.events.OrderDeleted
import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.OrderRecorded
import com.budgetbuddy.investments.events.PriceDeleted
import com.budgetbuddy.investments.events.PricesLoaded
import com.budgetbuddy.investments.events.UnitPrice
import com.budgetbuddy.investments.events.Units
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.flatMap
import com.budgetbuddy.sharedkernel.domain.map
// kordon:imports

/** A fund of a user with its orders, in the order they were recorded, and its prices. */
class Fund private constructor() : AggregateRoot<FundId, FundEvent>() {
    override lateinit var id: FundId
        private set
    lateinit var userId: UserId
        private set
    lateinit var details: FundDetails
        private set
    private val orders = linkedMapOf<OrderId, FundOrder>()
    private val prices = mutableMapOf<LocalDate, UnitPrice>()

    companion object {
        const val MAX_NAME_LENGTH = 80
        private const val MAX_MINOR = 100_000_000_000_00L
        private const val MAX_DECIMALS = 12
        private val MAX_NUMBER = BigDecimal("1000000000")

        fun create(
            id: FundId,
            userId: UserId,
            details: FundDetails,
        ): Outcome<FundError, Fund> = valid(details).map { Fund().apply { record(FundCreated(id, userId, it)) } }

        fun rebuild(history: List<FundEvent>): Fund {
            val fund = Fund()
            fund.loadFromHistory(history)
            return fund
        }

        private fun valid(details: FundDetails): Outcome<FundError, FundDetails> {
            val name = details.name.trim()
            val isin = Isin.valid(details.isin)
            return when {
                name.length !in 1..MAX_NAME_LENGTH -> Outcome.Failure(FundError.InvalidName)
                isin == null -> Outcome.Failure(FundError.InvalidIsin)
                else -> Outcome.Success(details.copy(name = name, isin = isin))
            }
        }

        /** Without zeros at the end, so equal numbers are equal; null if it is not above zero or is too long. */
        private fun BigDecimal.valid(): BigDecimal? =
            stripTrailingZeros().takeIf { it.signum() > 0 && it <= MAX_NUMBER && it.scale() <= MAX_DECIMALS }

        private fun valid(
            details: OrderDetails,
            today: LocalDate,
        ): Outcome<FundError, OrderDetails> {
            val units = details.units.value.valid()
            return when {
                details.amount.amountMinor !in 1..MAX_MINOR -> Outcome.Failure(FundError.InvalidAmount)
                units == null -> Outcome.Failure(FundError.InvalidUnits)
                details.date > today -> Outcome.Failure(FundError.FutureDate)
                details.executedOn?.let { it > details.date } == true -> Outcome.Failure(FundError.ExecutedAfterSettled)
                else -> Outcome.Success(details.copy(units = Units(units)))
            }
        }
    }

    fun accountOf(orderId: OrderId): AccountId? = orders[orderId]?.accountId

    fun change(newDetails: FundDetails): Outcome<FundError, Unit> =
        valid(newDetails).map { if (it != details) record(FundChanged(id, userId, it)) }

    /** [evenIfRepeated] records it though there is one just like it. */
    fun recordOrder(
        orderId: OrderId,
        order: OrderDetails,
        today: LocalDate,
        evenIfRepeated: Boolean = false,
    ): Outcome<FundError, Unit> {
        if (orderId in orders) return Outcome.Failure(FundError.AlreadyExists)
        return valid(order, today).flatMap { valid ->
            if (!evenIfRepeated &&
                orders.values.any { it.details.copy(executedOn = null) == valid.copy(executedOn = null) }
            ) {
                Outcome.Failure(FundError.OrderRepeated)
            } else {
                ifEnoughUnits(orders + (orderId to FundOrder(orderId, details.accountId, valid))) {
                    record(OrderRecorded(id, userId, orderId, details.accountId, valid))
                }
            }
        }
    }

    fun correctOrder(
        orderId: OrderId,
        order: OrderDetails,
        today: LocalDate,
    ): Outcome<FundError, Unit> {
        val current = orders[orderId] ?: return Outcome.Failure(FundError.OrderNotFound)
        return valid(order, today).flatMap { valid ->
            ifEnoughUnits(orders + (orderId to current.copy(details = valid))) {
                if (valid != current.details) record(OrderCorrected(id, userId, orderId, current.accountId, valid))
            }
        }
    }

    fun deleteOrder(orderId: OrderId): Outcome<FundError, Unit> {
        if (orderId !in orders) return Outcome.Failure(FundError.OrderNotFound)
        return ifEnoughUnits(orders - orderId) { record(OrderDeleted(id, userId, orderId)) }
    }

    private fun ifEnoughUnits(
        changed: Map<OrderId, FundOrder>,
        change: () -> Unit,
    ): Outcome<FundError, Unit> {
        if (Position.of(changed.values.toList()) == null) return Outcome.Failure(FundError.NotEnoughUnits)
        change()
        return Outcome.Success(Unit)
    }

    /** Adds the prices that are new and changes those that are different; the last one of a day wins. */
    fun loadPrices(
        loaded: List<DatedPrice>,
        today: LocalDate,
    ): Outcome<FundError, Unit> {
        val valid =
            loaded.associate { (date, price) ->
                if (date > today) return Outcome.Failure(FundError.FutureDate)
                date to UnitPrice(price.value.valid() ?: return Outcome.Failure(FundError.InvalidPrice))
            }
        val changed = valid.filter { (date, price) -> prices[date] != price }.toSortedMap()
        if (changed.isNotEmpty()) record(PricesLoaded(id, userId, changed.map { DatedPrice(it.key, it.value) }))
        return Outcome.Success(Unit)
    }

    fun deletePrice(date: LocalDate): Outcome<FundError, Unit> {
        if (date !in prices) return Outcome.Failure(FundError.PriceNotFound)
        record(PriceDeleted(id, userId, date))
        return Outcome.Success(Unit)
    }

    override fun apply(event: FundEvent) {
        when (event) {
            is FundCreated -> {
                id = event.fundId
                userId = event.userId
                details = event.details
            }

            is FundChanged -> {
                details = event.details
            }

            is OrderRecorded -> {
                orders[event.orderId] = FundOrder(event.orderId, event.accountId, event.details)
            }

            is OrderCorrected -> {
                orders[event.orderId] = FundOrder(event.orderId, event.accountId, event.details)
            }

            is OrderDeleted -> {
                orders -= event.orderId
            }

            is PricesLoaded -> {
                event.prices.forEach { prices[it.date] = it.price }
            }

            is PriceDeleted -> {
                prices -= event.date
            }
            // kordon:apply
        }
    }
}
