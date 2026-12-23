package com.budgetbuddy.sharedkernel.domain

/** Currencies a user can choose as base currency. All of them have two decimals. */
enum class Currency : ValueObject {
    EUR,
    USD,
    GBP,
    CHF,
}
