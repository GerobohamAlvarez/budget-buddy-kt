package com.budgetbuddy.identity.module

import java.time.Clock

import com.budgetbuddy.identity.application.handler.AccessTokenProjectionHandler
import com.budgetbuddy.identity.application.handler.ChangeAboutUserHandler
import com.budgetbuddy.identity.application.handler.ChangePasswordHandler
import com.budgetbuddy.identity.application.handler.ChangePreferencesHandler
import com.budgetbuddy.identity.application.handler.FirstTransactionProjectionHandler
import com.budgetbuddy.identity.application.handler.GetAboutUserHandler
import com.budgetbuddy.identity.application.handler.GetCredentialsVersionHandler
import com.budgetbuddy.identity.application.handler.GetProfileHandler
import com.budgetbuddy.identity.application.handler.IssueAccessTokenHandler
import com.budgetbuddy.identity.application.handler.ListAccessTokensHandler
import com.budgetbuddy.identity.application.handler.RegisterUserHandler
import com.budgetbuddy.identity.application.handler.RevokeAccessTokenHandler
import com.budgetbuddy.identity.application.handler.RevokeAllAccessTokensHandler
import com.budgetbuddy.identity.application.handler.UpdateProfileHandler
import com.budgetbuddy.identity.application.handler.UserDirectoryProjectionHandler
import com.budgetbuddy.identity.application.handler.UsersWithAccessTokensHandler
import com.budgetbuddy.identity.application.handler.VerifyAccessTokenHandler
import com.budgetbuddy.identity.application.handler.VerifyCredentialsHandler
import com.budgetbuddy.identity.application.port.AccessTokenView
import com.budgetbuddy.identity.application.port.PasswordHasher
import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.infrastructure.persistence.EventSourcedAccessTokenRepository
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
    clock: Clock,
    users: UserDirectory,
    accessTokens: AccessTokenView,
    passwordHasher: PasswordHasher,
) : ContextModule {
    private val userRepository = EventSourcedUserRepository(eventStore)
    private val accessTokenRepository = EventSourcedAccessTokenRepository(eventStore)
    // kordon:repositories

    override val commandHandlers: List<CommandHandler<*, *>> =
        listOf(
            RegisterUserHandler(userRepository, users, passwordHasher),
            UpdateProfileHandler(userRepository),
            ChangePreferencesHandler(userRepository, users),
            ChangePasswordHandler(userRepository, users, passwordHasher),
            IssueAccessTokenHandler(accessTokenRepository, clock),
            RevokeAccessTokenHandler(accessTokenRepository),
            RevokeAllAccessTokensHandler(accessTokenRepository, accessTokens),
            ChangeAboutUserHandler(userRepository),
            // kordon:command-handlers
        )
    override val queryHandlers: List<QueryHandler<*, *>> =
        listOf(
            VerifyCredentialsHandler(users, passwordHasher),
            GetProfileHandler(users),
            GetCredentialsVersionHandler(users),
            ListAccessTokensHandler(accessTokens),
            VerifyAccessTokenHandler(accessTokens, clock),
            UsersWithAccessTokensHandler(accessTokens),
            GetAboutUserHandler(users),
            // kordon:query-handlers
        )
    override val eventHandlers: List<EventHandler<*>> =
        listOf(
            UserDirectoryProjectionHandler(users),
            FirstTransactionProjectionHandler(users),
            AccessTokenProjectionHandler(accessTokens),
            // kordon:event-handlers
        )
}
