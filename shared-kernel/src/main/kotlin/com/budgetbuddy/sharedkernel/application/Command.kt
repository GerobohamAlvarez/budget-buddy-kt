package com.budgetbuddy.sharedkernel.application

/**
 * A request to change the system. Commands return no data: only success or a business error.
 *
 * @param E the business errors the command can fail with; `Nothing` if it cannot fail.
 *
 * Each context groups its commands in a `sealed interface` that extends this one.
 * The caller generates the identifiers of new aggregates (`OrderId()`), so they never need returning.
 */
interface Command<E>
