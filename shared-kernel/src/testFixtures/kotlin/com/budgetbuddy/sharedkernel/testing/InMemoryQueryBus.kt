package com.budgetbuddy.sharedkernel.testing

import kotlin.reflect.KClass

import com.budgetbuddy.sharedkernel.application.Query
import com.budgetbuddy.sharedkernel.application.QueryBus
import com.budgetbuddy.sharedkernel.application.QueryHandler

/** [QueryBus] in memory: one handler per query type; asking a query without handler fails. */
class InMemoryQueryBus : QueryBus {
    private val handlers = mutableMapOf<KClass<*>, QueryHandler<*, *>>()

    override fun register(handler: QueryHandler<*, *>) {
        require(
            handler.queryType !in handlers,
        ) { "A handler for ${handler.queryType.simpleName} is already registered" }
        handlers[handler.queryType] = handler
    }

    override suspend fun <R> ask(query: Query<R>): R {
        val handler = handlers[query::class] ?: error("No handler registered for ${query::class.simpleName}")
        @Suppress("UNCHECKED_CAST")
        return (handler as QueryHandler<Query<R>, R>).handle(query)
    }

    /** True if a handler is registered for [queryType]. */
    fun handles(queryType: KClass<*>): Boolean = queryType in handlers
}
