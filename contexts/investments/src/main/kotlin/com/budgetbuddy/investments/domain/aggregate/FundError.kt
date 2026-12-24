package com.budgetbuddy.investments.domain.aggregate

/** Business errors of [Fund]. A fund of another user is [NotFound]. */
sealed interface FundError {
    data object NotFound : FundError

    data object AlreadyExists : FundError

    /** 1 to 80 characters. */
    data object InvalidName : FundError

    data object InvalidIsin : FundError

    /** The user already has a fund with that ISIN. */
    data object IsinTaken : FundError

    /** The account is not of the user, or it is not an investment one. */
    data object AccountNotFound : FundError

    data object AccountArchived : FundError

    /** Only funds in euros, so the base currency of the user must be the euro. */
    data object NotInEuros : FundError

    data object OrderNotFound : FundError

    data object InvalidAmount : FundError

    /** Above zero and with up to 12 decimals. */
    data object InvalidUnits : FundError

    /** Above zero and with up to 12 decimals. */
    data object InvalidPrice : FundError

    /** Only what already happened is recorded. */
    data object FutureDate : FundError

    /** An order cannot be executed after the day it was charged or paid. */
    data object ExecutedAfterSettled : FundError

    /** Some sale, this one or a later one, would have more units than there were that day. */
    data object NotEnoughUnits : FundError

    /** There is an order with the same side, date, amount and units; the user can record it anyway. */
    data object OrderRepeated : FundError

    data object PriceNotFound : FundError
}
