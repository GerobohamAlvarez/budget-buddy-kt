package com.budgetbuddy.sharedkernel.domain

/** Identifier of a user. Shared by every context: all data belongs to one user. */
class UserId(
    value: String = Identity.generate(),
) : Identity(value)
