package com.budgetbuddy.sharedkernel.domain

/**
 * A broken invariant that should never happen if the code is correct, for example a value object
 * built with invalid data.
 *
 * Expected business errors (no stock, invalid state transition) are not exceptions: return them
 * as `Outcome.Failure` with the aggregate's sealed error type.
 */
abstract class DomainException(
    message: String,
) : RuntimeException(message)
