package com.budgetbuddy.investments.events

import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.ValueObject

/** Events of `Fund`: a fund of a user, the orders they already placed and the prices they loaded. */
@Serializable
sealed interface FundEvent : DomainEvent {
    val fundId: FundId
    val userId: UserId
}

/** New orders are paid from [accountId]; those that are already recorded keep theirs. */
@Serializable
data class FundDetails(
    val name: String,
    val isin: String,
    @Contextual val accountId: AccountId,
) : ValueObject

enum class OrderSide : ValueObject {
    BUY,
    SELL,
}

/**
 * A settled order: [amount] is what was really charged or paid, always positive, on [date]. [executedOn] is the day of
 * the price it got, if the user knows it.
 */
@Serializable
data class OrderDetails(
    val side: OrderSide,
    @Contextual val date: LocalDate,
    @Contextual val amount: Money,
    @Contextual val units: Units,
    @Contextual val executedOn: LocalDate? = null,
) : ValueObject

@Serializable
data class DatedPrice(
    @Contextual val date: LocalDate,
    @Contextual val price: UnitPrice,
) : ValueObject

@Serializable
@SerialName("investments.FundCreated.v1")
data class FundCreated(
    @Contextual override val fundId: FundId,
    @Contextual override val userId: UserId,
    val details: FundDetails,
) : FundEvent

@Serializable
@SerialName("investments.FundChanged.v1")
data class FundChanged(
    @Contextual override val fundId: FundId,
    @Contextual override val userId: UserId,
    val details: FundDetails,
) : FundEvent

@Serializable
@SerialName("investments.OrderRecorded.v1")
data class OrderRecorded(
    @Contextual override val fundId: FundId,
    @Contextual override val userId: UserId,
    @Contextual val orderId: OrderId,
    @Contextual val accountId: AccountId,
    val details: OrderDetails,
) : FundEvent

@Serializable
@SerialName("investments.OrderCorrected.v1")
data class OrderCorrected(
    @Contextual override val fundId: FundId,
    @Contextual override val userId: UserId,
    @Contextual val orderId: OrderId,
    @Contextual val accountId: AccountId,
    val details: OrderDetails,
) : FundEvent

@Serializable
@SerialName("investments.OrderDeleted.v1")
data class OrderDeleted(
    @Contextual override val fundId: FundId,
    @Contextual override val userId: UserId,
    @Contextual val orderId: OrderId,
) : FundEvent

/** Every price of a load that is new or different; the history of a fund may bring thousands at once. */
@Serializable
@SerialName("investments.PricesLoaded.v1")
data class PricesLoaded(
    @Contextual override val fundId: FundId,
    @Contextual override val userId: UserId,
    val prices: List<DatedPrice>,
) : FundEvent

@Serializable
@SerialName("investments.PriceDeleted.v1")
data class PriceDeleted(
    @Contextual override val fundId: FundId,
    @Contextual override val userId: UserId,
    @Contextual val date: LocalDate,
) : FundEvent
