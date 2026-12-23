package com.budgetbuddy.sharedkernel.application

/**
 * A request to read data. Queries never change state.
 *
 * @param R the data the query returns.
 *
 * Each context groups its queries in a `sealed interface` that extends this one.
 */
interface Query<R>
