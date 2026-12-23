package com.budgetbuddy.identity.module

import com.budgetbuddy.identity.application.handler.ChangePreferencesHandler
import com.budgetbuddy.identity.application.handler.FirstTransactionProjectionHandler
import com.budgetbuddy.identity.application.handler.GetProfileHandler
import com.budgetbuddy.identity.application.handler.RegisterUserHandler
import com.budgetbuddy.identity.application.handler.UpdateProfileHandler
import com.budgetbuddy.identity.application.handler.UserDirectoryProjectionHandler
import com.budgetbuddy.identity.application.handler.VerifyCredentialsHandler
import com.budgetbuddy.identity.application.port.PasswordHasher
import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.infrastructure.persistence.EventSourcedUserRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.ContextModule
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.infrastructure.EventStore
// kordon:imports

/**
 * Wiring of the identity context: its repositories and handlers, built with plain constructors.
 * `kordon add` inserts new lines above each `// kordon:` marker; keep the markers.
 */
class IdentityModule(
    eventStore: EventStore,
    users: UserDirectory,
    passwordHasher: PasswordHasher,
) : ContextModule {
    private val userRepository = EventSourcedUserRepository(eventStore)
    // kordon:repositories

    override val commandHandlers: List<CommandHandler<*, *>> =
        listOf(
            RegisterUserHandler(userRepository, users, passwordHasher),
            UpdateProfileHandler(userRepository),
            ChangePreferencesHandler(userRepository, users),
            // kordon:command-handlers
        )
    override val queryHandlers: List<QueryHandler<*, *>> =
        listOf(
            VerifyCredentialsHandler(users, passwordHasher),
            GetProfileHandler(users),
            // kordon:query-handlers
        )
    override val eventHandlers: List<EventHandler<*>> =
        listOf(
            UserDirectoryProjectionHandler(users),
            FirstTransactionProjectionHandler(users),
            // kordon:event-handlers
        )
}
