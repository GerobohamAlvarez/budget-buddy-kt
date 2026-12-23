package com.budgetbuddy.ledger.events

import com.budgetbuddy.sharedkernel.domain.ValueObject

/** What the icon of a category stands for; each client draws it its own way. */
enum class CategoryIcon : ValueObject {
    FOOD,
    HOME,
    LEISURE,
    CLOTHES,
    TRANSPORT,
    HEALTH,
    WORK,
    SPORT,
    ENERGY,
    SCREEN,
    TRAVEL,
    GIFT,
    EDUCATION,
    CAR,
    REFUND,
    OTHER,
}
