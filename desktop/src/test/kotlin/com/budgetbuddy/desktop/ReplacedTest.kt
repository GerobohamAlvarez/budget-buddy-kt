package com.budgetbuddy.desktop

import java.io.File
import java.sql.DriverManager
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertTrue

import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir

/** An installer puts another version while the app is open. */
class ReplacedTest {
    @TempDir
    lateinit var folder: File

    @Test
    fun `the app knows when its files are of another version`() {
        val settings = File(folder, "Budget Buddy.cfg").apply { writeText("version=1.0.0") }
        val watch = ProgramWatch(settings)
        assertFalse(watch.wasReplaced())
        settings.delete()
        assertTrue(watch.wasReplaced())
        settings.writeText("version=1.0.1")
        assertTrue(watch.wasReplaced())
        assertFalse(ProgramWatch(null).wasReplaced())
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    fun `without its programs the database ends and loses nothing`() {
        fun postgres(programs: File) = LocalPostgres(programs, File(folder, "data"), File(folder, "logs"), "secret")

        // A process that was being born when the database ended can keep its port, and nobody answers there.
        val access =
            Properties().apply {
                put("user", LocalPostgres.USER)
                put("password", "secret")
                put("socketTimeout", "10")
            }

        fun query(
            url: String,
            sql: String,
        ) = DriverManager.getConnection(url, access).use { connection ->
            connection.createStatement().use { statement ->
                if (statement.execute(sql)) statement.resultSet.run { next().let { getInt(1) } } else null
            }
        }

        val good = postgres(LocalPostgres.installed())
        val before = good.start()
        query(before, "CREATE TABLE kept AS SELECT 7 AS number")
        postgres(File(folder, "gone")).stop()
        assertFails { query(before, "SELECT 1") }
        // pg_ctl takes what is left of a start of two seconds ago for the new one.
        Thread.sleep(3_000)
        try {
            assertEquals(7, query(good.start(), "SELECT number FROM kept"))
        } finally {
            good.stop()
        }
    }
}
