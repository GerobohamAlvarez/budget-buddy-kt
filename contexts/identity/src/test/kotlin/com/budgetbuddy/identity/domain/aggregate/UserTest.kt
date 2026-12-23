package com.budgetbuddy.identity.domain.aggregate

import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

import com.budgetbuddy.identity.domain.policy.CredentialsPolicy
import com.budgetbuddy.identity.events.Email
import com.budgetbuddy.identity.events.PasswordHash
import com.budgetbuddy.identity.events.PasswordSet
import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.identity.events.PreferencesChanged
import com.budgetbuddy.identity.events.ProfileUpdated
import com.budgetbuddy.identity.events.Theme
import com.budgetbuddy.identity.events.UserEvent
import com.budgetbuddy.identity.events.UserRegistered
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.AggregateTest

/** Tests of [User]: given past events, when a business method runs, then the recorded events or the failure. */
class UserTest : AggregateTest<User, UserEvent>(User::rebuild) {
    private val id = UserId("ana")
    private val email = Email("ana@example.com")
    private val hash = PasswordHash("hash")
    private val registered = UserRegistered(id, email, "Ana", Preferences())

    private fun register(name: String) = User.register(id, email, hash, name, Preferences())

    @Test
    fun `registers with a trimmed name`() {
        creating { (register(" Ana ") as Outcome.Success).value }.thenEvents(registered, PasswordSet(id, hash))
    }

    @Test
    fun `needs a name of a sensible length`() {
        assertEquals(Outcome.Failure(UserError.InvalidName), register("  "))
        assertEquals(Outcome.Failure(UserError.InvalidName), register("a".repeat(81)))
        given(registered).`when` { it.updateProfile("") }.thenFailure(UserError.InvalidName)
    }

    @Test
    fun `updates the name only when it changes`() {
        given(registered).`when` { it.updateProfile("Ana B") }.thenEvents(ProfileUpdated(id, "Ana B"))
        given(registered).`when` { it.updateProfile("Ana") }.thenEvents()
    }

    @Test
    fun `base currency is fixed once there are transactions`() {
        val dollars = Preferences(baseCurrency = Currency.USD)
        val dark = Preferences(theme = Theme.DARK)
        given(registered)
            .`when` { it.changePreferences(dollars, hasTransactions = false) }
            .thenEvents(PreferencesChanged(id, dollars))
        given(registered)
            .`when` { it.changePreferences(dollars, hasTransactions = true) }
            .thenFailure(UserError.BaseCurrencyLocked)
        given(registered)
            .`when` { it.changePreferences(dark, hasTransactions = true) }
            .thenEvents(PreferencesChanged(id, dark))
    }

    @Test
    fun `checks what the user types`() {
        assertEquals(Outcome.Success(email), CredentialsPolicy.email(" Ana@Example.com "))
        for (typed in listOf("", "ana", "ana@", "@example.com", "ana@example", "a na@example.com")) {
            assertEquals(Outcome.Failure(UserError.InvalidEmail), CredentialsPolicy.email(typed), typed)
        }
        assertEquals(Outcome.Success(Unit), CredentialsPolicy.password("0123456789", email))
        assertEquals(Outcome.Failure(UserError.WeakPassword), CredentialsPolicy.password("012345678", email))
        assertEquals(Outcome.Failure(UserError.WeakPassword), CredentialsPolicy.password("ANA@example.com", email))
    }
}
