package com.budgetbuddy.sharedkernel.application

/**
 * The wiring of one bounded context: its repositories and handlers, built with plain constructors.
 * The bootstrap in `app` registers these handlers in the buses; it never knows the concrete ones.
 */
interface ContextModule {
    val commandHandlers: List<CommandHandler<*, *>>
    val queryHandlers: List<QueryHandler<*, *>>
    val eventHandlers: List<EventHandler<*>>
}
