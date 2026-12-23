package com.budgetbuddy.sharedkernel.application

import kotlin.reflect.KClass

/** Handles one query type and returns its data. Never changes state. */
interface QueryHandler<Q : Query<R>, R> {
    /** The query this handler handles; the [QueryBus] routes by it. */
    val queryType: KClass<Q>

    suspend fun handle(query: Q): R
}
