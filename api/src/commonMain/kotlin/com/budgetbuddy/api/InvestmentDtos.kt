package com.budgetbuddy.api

import kotlinx.serialization.Serializable

// Units and prices are decimal numbers in a text, like "13.0548", so they keep all their decimals.

@Serializable
data class FundRequest(
    val name: String,
    val isin: String,
    val accountId: String,
)

/** Every fund of the user, and how all of them went at the end of each month, up to 12. */
@Serializable
data class PortfolioDto(
    val funds: List<FundDto>,
    val history: List<PortfolioPointDto> = emptyList(),
)

/** [day] is the end of a month, or today. */
@Serializable
data class PortfolioPointDto(
    val day: String,
    val valueMinor: Long,
    val costMinor: Long,
)

/**
 * [valueMinor] is null without any price: it is unknown, not zero. [price] is the last one, of [priceOn].
 * [lots] has what is left of each purchase, the oldest first, and [orders] the newest first.
 */
@Serializable
data class FundDto(
    val id: String,
    val name: String,
    val isin: String,
    val accountId: String,
    val units: String,
    val costMinor: Long,
    val valueMinor: Long? = null,
    val price: String? = null,
    val priceOn: String? = null,
    val lots: List<LotDto> = emptyList(),
    val orders: List<OrderDto> = emptyList(),
    val sales: List<SaleDto> = emptyList(),
)

/**
 * What a sale gained: [lots] has the purchases its units come from. [soldOn] and the [SoldLotDto.boughtOn] are the days
 * the orders were executed, if they are known, and those of the charge if not. [paidOn] is when the money came.
 */
@Serializable
data class SaleDto(
    val orderId: String,
    val soldOn: String,
    val paidOn: String,
    val lots: List<SoldLotDto>,
)

@Serializable
data class SoldLotDto(
    val boughtOn: String,
    val units: String,
    val costMinor: Long,
    val proceedsMinor: Long,
)

/** [price] is what each unit cost. */
@Serializable
data class LotDto(
    val boughtOn: String,
    val units: String,
    val price: String,
    val costMinor: Long,
    val valueMinor: Long? = null,
)

/** [side] is `buy` or `sell`; [price] is the amount between the units. */
@Serializable
data class OrderDto(
    val id: String,
    val side: String,
    val date: String,
    val amountMinor: Long,
    val units: String,
    val price: String,
    val executedOn: String? = null,
)

/** Without [evenIfRepeated], a new order just like another one of the fund is an error `order_repeated`. */
@Serializable
data class OrderRequest(
    val side: String,
    val date: String,
    val amountMinor: Long,
    val units: String,
    val evenIfRepeated: Boolean = false,
    val executedOn: String? = null,
)

@Serializable
data class PriceDto(
    val date: String,
    val price: String,
)

/** The columns are found if they are null. [fundId] is the fund of the rows without an ISIN. */
@Serializable
data class PricesFileRequest(
    val contentBase64: String,
    val fundId: String? = null,
    val dateColumn: Int? = null,
    val priceColumn: Int? = null,
)

@Serializable
data class PricesPreviewDto(
    val columns: List<String>,
    val dateColumn: Int? = null,
    val priceColumn: Int? = null,
    val isinColumn: Int? = null,
    val rows: List<PriceRowDto> = emptyList(),
)

/**
 * [status] is `new`, `changed` (it was [previous]), `repeated`, `unreadable` or `unknown_fund`; only the first two
 * change something.
 */
@Serializable
data class PriceRowDto(
    val status: String,
    val fundId: String? = null,
    val isin: String? = null,
    val date: String? = null,
    val price: String? = null,
    val previous: String? = null,
)

@Serializable
data class LoadPricesRequest(
    val prices: List<FundPriceDto>,
)

@Serializable
data class FundPriceDto(
    val fundId: String,
    val date: String,
    val price: String,
)
