package com.budgetbuddy.platform.database

import java.io.ByteArrayOutputStream
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

import com.budgetbuddy.platform.testing.TestDatabase

class DatabaseBackupTest {
    private val source = TestDatabase.create()
    private val target = TestDatabase.create()

    @AfterTest
    fun close() {
        source.close()
        target.close()
    }

    private suspend fun Database.add(
        stream: String,
        data: String,
    ) = execute(
        "INSERT INTO events (stream_id, version, type, data, occurred_on) VALUES (?, 1, 't', ?::jsonb, now())",
        stream,
        data,
    )

    private suspend fun Database.rows() =
        query("SELECT stream_id, data, occurred_on FROM events ORDER BY position") {
            Triple(it.getString(1), it.getString(2), it.getTimestamp(3))
        }

    private suspend fun backup(): ByteArray =
        ByteArrayOutputStream().also { DatabaseBackup(source).write(it) }.toByteArray()

    @Test
    fun `brings everything back in its order and replaces what there was`() =
        runBlocking {
            assertTrue(DatabaseBackup(source).isEmpty())
            source.add("b", """{"text": "Café\n\t\\ «ñ» 😀"}""")
            source.add("a", """{"n": 1.10}""")
            source.execute(
                "INSERT INTO mcp_calls (user_id, token_name, tool, called_at) VALUES ('ana', 'x', 'y', now())",
            )
            target.add("old", "{}")
            target.execute("INSERT INTO projections (name, version) VALUES ('users', 1)")
            DatabaseBackup(target).restore(backup().inputStream())
            assertEquals(source.rows(), target.rows())
            assertEquals(listOf(null), target.query("SELECT error_code FROM mcp_calls") { it.getString(1) })
            // Everything has to be rebuilt.
            assertEquals(emptyList(), target.query("SELECT name FROM projections") { it.getString(1) })
            target.add("after", "{}")
            assertEquals("after", target.rows().last().first)
        }

    @Test
    fun `a file that is cut or is something else changes nothing`() =
        runBlocking {
            source.add("a", "{}")
            target.add("old", "{}")
            val whole = backup()
            listOf(ByteArray(0), "hello".toByteArray(), whole.copyOf(whole.size / 2)).forEach { broken ->
                assertFailsWith<Exception> { DatabaseBackup(target).restore(broken.inputStream()) }
                assertEquals(listOf("old"), target.rows().map { it.first })
            }
        }
}
