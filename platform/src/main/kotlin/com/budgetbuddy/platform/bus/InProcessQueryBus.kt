package com.budgetbuddy.platform.bus

import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KClass

import com.budgetbuddy.sharedkernel.application.Query
import com.budgetbuddy.sharedkernel.application.QueryBus
import com.budgetbuddy.sharedkernel.application.QueryHandler

/** [QueryBus] that calls the handler directly, in the caller's coroutine. */
class InProcessQueryBus : QueryBus {
    private val handlers = ConcurrentHashMap<KClass<*>, QueryHandler<*, *>>()

    override fun register(handler: QueryHandler<*, *>) {
        val previous = handlers.putIfAbsent(handler.queryType, handler)
        require(previous == null) { "A handler for ${handler.queryType.simpleName} is already registered" }
    }

    override suspend fun <R> ask(query: Query<R>): R {
        val handler = handlers[query::class] ?: error("No handler registered for ${query::class.simpleName}")
        @Suppress("UNCHECKED_CAST")
        return (handler as QueryHandler<Query<R>, R>).handle(query)
    }
}
