package com.budgetbuddy.identity.application.handler

import kotlin.test.assertEquals
import kotlin.test.assertNull

import org.junit.jupiter.api.Test

import com.budgetbuddy.identity.application.port.UserRecord
import com.budgetbuddy.identity.application.query.GetAboutUserQuery
import com.budgetbuddy.identity.events.AboutUser
import com.budgetbuddy.identity.events.AboutUserChanged
import com.budgetbuddy.identity.events.Email
import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.identity.infrastructure.readmodel.InMemoryUserDirectory
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.QueryHandlerTest

/** Tests of [GetAboutUserHandler]. */
class GetAboutUserHandlerTest : QueryHandlerTest() {
    private val users = InMemoryUserDirectory()
    private val handler = GetAboutUserHandler(users)
    private val ana = UserId("ana")

    @Test
    fun `returns the last thing the user said, and nothing is shared at first`() =
        test {
            assertNull(handler.handle(GetAboutUserQuery(ana)))
            users.save(UserRecord(ana, Email("ana@example.com"), "Ana", Preferences()))
            assertEquals(false, handler.handle(GetAboutUserQuery(ana))?.shared)
            UserDirectoryProjectionHandler(users).handle(AboutUserChanged(ana, AboutUser(people = 3)))
            assertEquals(AboutUser(people = 3), handler.handle(GetAboutUserQuery(ana)))
        }
}
