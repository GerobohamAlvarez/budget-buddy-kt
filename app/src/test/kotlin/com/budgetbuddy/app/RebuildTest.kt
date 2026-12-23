package com.budgetbuddy.app

import java.time.Clock
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

/** Read models can always be recovered from the events. */
class RebuildTest : ApiTest() {
    @Test
    fun `an empty read model is rebuilt at start`() =
        api {
            val ana = signedIn("ana")
            backend.start()
            val before = ana.profile()
            database.execute("TRUNCATE users, projections")
            Backend(backend.config, database, Clock.systemUTC()).start()
            assertEquals(before, ana.profile())
        }
}
