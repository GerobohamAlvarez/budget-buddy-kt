package com.budgetbuddy.investments.application.command

import java.time.LocalDate

import com.budgetbuddy.investments.domain.aggregate.FundError
import com.budgetbuddy.investments.events.DatedPrice
import com.budgetbuddy.investments.events.FundDetails
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.UserId

/** [currency] is the one of the accounts of the user. */
data class CreateFundCommand(
    val fundId: FundId,
    val userId: UserId,
    val details: FundDetails,
    val currency: Currency,
) : InvestmentsCommand<FundError>

data class ChangeFundCommand(
    val fundId: FundId,
    val userId: UserId,
    val details: FundDetails,
) : InvestmentsCommand<FundError>

/** Without [evenIfRepeated] it fails if there is an order just like it. */
data class RecordOrderCommand(
    val orderId: OrderId,
    val fundId: FundId,
    val userId: UserId,
    val details: OrderDetails,
    val evenIfRepeated: Boolean = false,
) : InvestmentsCommand<FundError>

data class CorrectOrderCommand(
    val orderId: OrderId,
    val fundId: FundId,
    val userId: UserId,
    val details: OrderDetails,
) : InvestmentsCommand<FundError>

data class DeleteOrderCommand(
    val orderId: OrderId,
    val fundId: FundId,
    val userId: UserId,
) : InvestmentsCommand<FundError>

/** Loads the prices of several funds, or none if one is not valid. Those that are already there change nothing. */
data class LoadPricesCommand(
    val userId: UserId,
    val prices: Map<FundId, List<DatedPrice>>,
) : InvestmentsCommand<FundError>

data class DeletePriceCommand(
    val fundId: FundId,
    val userId: UserId,
    val date: LocalDate,
) : InvestmentsCommand<FundError>
