package com.budgetbuddy.identity

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll

import org.junit.jupiter.api.Test

import com.budgetbuddy.identity.application.command.ChangeAboutUserCommand
import com.budgetbuddy.identity.application.command.ChangePasswordCommand
import com.budgetbuddy.identity.application.command.ChangePreferencesCommand
import com.budgetbuddy.identity.application.command.IdentityCommand
import com.budgetbuddy.identity.application.command.IssueAccessTokenCommand
import com.budgetbuddy.identity.application.command.RegisterUserCommand
import com.budgetbuddy.identity.application.command.RevokeAccessTokenCommand
import com.budgetbuddy.identity.application.command.UpdateProfileCommand
import com.budgetbuddy.identity.application.port.PasswordHasher
import com.budgetbuddy.identity.application.query.GetAboutUserQuery
import com.budgetbuddy.identity.application.query.GetCredentialsVersionQuery
import com.budgetbuddy.identity.application.query.GetProfileQuery
import com.budgetbuddy.identity.application.query.IdentityQuery
import com.budgetbuddy.identity.application.query.ListAccessTokensQuery
import com.budgetbuddy.identity.application.query.Profile
import com.budgetbuddy.identity.application.query.VerifyAccessTokenQuery
import com.budgetbuddy.identity.application.query.VerifyCredentialsQuery
import com.budgetbuddy.identity.domain.aggregate.AccessTokenError
import com.budgetbuddy.identity.domain.aggregate.UserError
import com.budgetbuddy.identity.events.AboutUser
import com.budgetbuddy.identity.events.AccessScope
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.identity.events.Language
import com.budgetbuddy.identity.events.PasswordHash
import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.identity.infrastructure.readmodel.InMemoryUserDirectory
import com.budgetbuddy.identity.module.IdentityModule
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.ContextTest

/** Tests of the whole identity context: the real module on in-memory infrastructure. */
class IdentityContextTest :
    ContextTest<IdentityModule>(
        commands = IdentityCommand::class,
        queries = IdentityQuery::class,
        module = { infra ->
            IdentityModule(
                infra.eventStore,
                infra.clock,
                InMemoryUserDirectory(),
                InMemoryAccessTokenView(),
                PlainHasher,
            )
        },
    ) {
    private object PlainHasher : PasswordHasher {
        override suspend fun hash(password: String) = PasswordHash("hashed-$password")

        override suspend fun matches(
            password: String,
            hash: PasswordHash,
        ) = hash.value == "hashed-$password"
    }

    private val ana = UserId("ana")

    private fun register(
        userId: UserId = ana,
        email: String = "ana@example.com",
        password: String = "correct horse",
    ) = RegisterUserCommand(userId, email, password, "Ana", Preferences())

    @Test
    fun `a registered user can sign in`() =
        test {
            assertSuccess(dispatch(register()))
            assertEquals(ana, ask(VerifyCredentialsQuery("ANA@example.com ", "correct horse")))
            assertNull(ask(VerifyCredentialsQuery("ana@example.com", "wrong horse")))
            assertNull(ask(VerifyCredentialsQuery("eva@example.com", "correct horse")))
            assertNull(ask(VerifyCredentialsQuery("nonsense", "correct horse")))
        }

    @Test
    fun `rejects a repeated email, a bad email and a weak password`() =
        test {
            assertSuccess(dispatch(register()))
            assertFailure(UserError.EmailAlreadyRegistered, dispatch(register(UserId("eva"), "Ana@example.com")))
            assertFailure(UserError.AlreadyExists, dispatch(register(email = "eva@example.com")))
            assertFailure(UserError.InvalidEmail, dispatch(register(UserId("eva"), "eva")))
            assertFailure(UserError.WeakPassword, dispatch(register(UserId("eva"), "eva@example.com", "short")))
        }

    @Test
    fun `only one of several simultaneous registrations of an email wins`() =
        test {
            val outcomes = (1..10).map { async { dispatch(register(UserId("user-$it"))) } }.awaitAll()
            assertEquals(1, outcomes.count { it is Outcome.Success })
        }

    @Test
    fun `profile and preferences change only for their user`() =
        test {
            val eva = UserId("eva")
            assertSuccess(dispatch(register()))
            assertSuccess(dispatch(register(eva, "eva@example.com")))
            val english = Preferences(language = Language.ENGLISH)
            assertSuccess(dispatch(UpdateProfileCommand(ana, "Ana B")))
            assertSuccess(dispatch(ChangePreferencesCommand(ana, english)))
            assertEquals(Profile("ana@example.com", "Ana B", english, false), ask(GetProfileQuery(ana)))
            assertEquals(Profile("eva@example.com", "Ana", Preferences(), false), ask(GetProfileQuery(eva)))
        }

    @Test
    fun `says something about their life, if it can be true`() =
        test {
            assertSuccess(dispatch(register()))
            val about = AboutUser(people = 2, dependents = 1, debtInterest = 325, note = " A dog ")
            assertSuccess(dispatch(ChangeAboutUserCommand(ana, about)))
            assertEquals(about.copy(note = "A dog"), ask(GetAboutUserQuery(ana)))
            for (wrong in listOf(
                AboutUser(people = 0),
                AboutUser(people = 2, dependents = 2),
                AboutUser(debtMinor = -1),
                AboutUser(debtInterest = 10_001),
                AboutUser(cushionMonths = 61),
                AboutUser(note = "a".repeat(501)),
            )) {
                assertFailure(UserError.InvalidAbout, dispatch(ChangeAboutUserCommand(ana, wrong)))
            }
        }

    @Test
    fun `an unknown user has no profile`() =
        test {
            assertNull(ask(GetProfileQuery(ana)))
            assertFailure(UserError.NotFound, dispatch(UpdateProfileCommand(ana, "Ana")))
            assertFailure(UserError.NotFound, dispatch(ChangeAboutUserCommand(ana, AboutUser())))
            assertFailure(UserError.NotFound, dispatch(ChangePreferencesCommand(ana, Preferences())))
        }

    @Test
    fun `a new password needs the current one and ends the old sessions`() =
        test {
            assertSuccess(dispatch(register()))
            val version = ask(GetCredentialsVersionQuery(ana))
            val change = ChangePasswordCommand(ana, "correct horse", "battery staple")
            assertFailure(UserError.WrongPassword, dispatch(change.copy(currentPassword = "wrong horse")))
            assertFailure(UserError.WeakPassword, dispatch(change.copy(newPassword = "short")))
            assertFailure(UserError.NotFound, dispatch(change.copy(userId = UserId("nobody"))))
            assertEquals(version, ask(GetCredentialsVersionQuery(ana)))
            assertSuccess(dispatch(change))
            assertEquals(false, version == ask(GetCredentialsVersionQuery(ana)))
            assertNull(ask(VerifyCredentialsQuery("ana@example.com", "correct horse")))
            assertEquals(ana, ask(VerifyCredentialsQuery("ana@example.com", "battery staple")))
            assertNull(ask(GetCredentialsVersionQuery(UserId("nobody"))))
        }

    @Test
    fun `an access token works until its user revokes it`() =
        test {
            val hash = TokenHash("hash")
            val issue = IssueAccessTokenCommand(AccessTokenId("t"), ana, "Claude", AccessScope.READ, hash)
            assertSuccess(dispatch(issue))
            assertFailure(AccessTokenError.AlreadyExists, dispatch(issue))
            assertEquals(ana, ask(VerifyAccessTokenQuery(hash))?.userId)
            assertNull(ask(VerifyAccessTokenQuery(TokenHash("other"))))
            assertEquals(listOf("Claude"), ask(ListAccessTokensQuery(ana)).map { it.name })
            assertEquals(emptyList(), ask(ListAccessTokensQuery(UserId("eva"))))
            assertFailure(
                AccessTokenError.NotFound,
                dispatch(RevokeAccessTokenCommand(issue.tokenId, UserId("eva"))),
            )
            assertSuccess(dispatch(RevokeAccessTokenCommand(issue.tokenId, ana)))
            assertNull(ask(VerifyAccessTokenQuery(hash)))
        }
}
