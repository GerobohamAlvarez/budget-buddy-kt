package com.budgetbuddy.budgeting.events

import com.budgetbuddy.sharedkernel.domain.ValueObject

/** What the icon of a savings goal stands for; each client draws it its own way. */
enum class GoalIcon : ValueObject {
    FLAG,
    SAVINGS,
    SHIELD,
    HOME,
    CAR,
    TRAVEL,
    GIFT,
    EDUCATION,
    HEALTH,
    WORK,
    SCREEN,
    LEISURE,
    SPORT,
    CLOTHES,
}
