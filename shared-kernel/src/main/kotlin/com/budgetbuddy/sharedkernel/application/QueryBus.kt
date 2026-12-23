package com.budgetbuddy.sharedkernel.application

/** Routes each query to the handler registered for its type. The implementation is yours. */
interface QueryBus {
    fun register(handler: QueryHandler<*, *>)

    suspend fun <R> ask(query: Query<R>): R
}
