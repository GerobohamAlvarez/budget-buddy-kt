package com.budgetbuddy.platform.bus

import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KClass

import com.budgetbuddy.sharedkernel.application.Command
import com.budgetbuddy.sharedkernel.application.CommandBus
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome

/** [CommandBus] that calls the handler directly, in the caller's coroutine. */
class InProcessCommandBus : CommandBus {
    private val handlers = ConcurrentHashMap<KClass<*>, CommandHandler<*, *>>()

    override fun register(handler: CommandHandler<*, *>) {
        val previous = handlers.putIfAbsent(handler.commandType, handler)
        require(previous == null) { "A handler for ${handler.commandType.simpleName} is already registered" }
    }

    override suspend fun <E> dispatch(command: Command<E>): Outcome<E, Unit> {
        val handler = handlers[command::class] ?: error("No handler registered for ${command::class.simpleName}")
        @Suppress("UNCHECKED_CAST")
        return (handler as CommandHandler<Command<E>, E>).handle(command)
    }
}
