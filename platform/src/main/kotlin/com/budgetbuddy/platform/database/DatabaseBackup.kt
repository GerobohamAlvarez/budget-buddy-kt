package com.budgetbuddy.platform.database

import java.io.InputStream
import java.io.OutputStream
import java.sql.Connection
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

import org.postgresql.PGConnection
import org.postgresql.copy.CopyManager

/** The file is not a backup, or it is cut. */
class InvalidBackup(
    message: String,
) : Exception(message)

/**
 * Backups of the only data that cannot be calculated: the events and the calls of the assistants. The read models are
 * rebuilt from the events, so a backup does not depend on their tables nor on the version of Postgres.
 */
class DatabaseBackup(
    private val database: Database,
) {
    suspend fun isEmpty(): Boolean = database.query("SELECT 1 FROM events LIMIT 1") { true }.isEmpty()

    /** Writes a zip with everything there is now. */
    suspend fun write(output: OutputStream) {
        database.transaction { connection ->
            val zip = ZipOutputStream(output)
            val rows =
                TABLES.map { table ->
                    zip.putNextEntry(ZipEntry(table.name))
                    val copied =
                        connection.copy().copyOut(
                            "COPY (SELECT ${table.columns} FROM ${table.name} ORDER BY ${table.order}) TO STDOUT",
                            zip,
                        )
                    zip.closeEntry()
                    copied
                }
            // The last entry, so a file that was cut does not have it.
            zip.putNextEntry(ZipEntry(MANIFEST))
            zip.write((listOf<Any>(FORMAT) + rows).joinToString("\n").toByteArray())
            zip.closeEntry()
            zip.finish()
        }
    }

    /**
     * Replaces everything with what [input] has. The read models are left empty and pending to be rebuilt: rebuild them
     * in the same transaction, so that it is all restored or nothing changes.
     */
    suspend fun restore(input: InputStream) {
        database.transaction { connection ->
            val tables =
                database.query(
                    "SELECT quote_ident(tablename) FROM pg_tables " +
                        "WHERE schemaname = current_schema() AND tablename <> 'flyway_schema_history'",
                ) { it.getString(1) }
            database.execute("TRUNCATE ${tables.joinToString()} RESTART IDENTITY")
            val zip = ZipInputStream(input)
            val rows =
                TABLES.map { table ->
                    if (zip.nextEntry?.name != table.name) throw InvalidBackup("${table.name} is missing")
                    connection.copy().copyIn("COPY ${table.name} (${table.columns}) FROM STDIN", zip)
                }
            if (zip.nextEntry?.name != MANIFEST) throw InvalidBackup("The file is cut")
            val manifest = zip.readBytes().decodeToString().lines()
            if (manifest != (listOf<Any>(FORMAT) + rows).map { it.toString() }) {
                throw InvalidBackup("It says $manifest and has $rows")
            }
        }
    }

    private fun Connection.copy(): CopyManager = unwrap(PGConnection::class.java).copyAPI

    private class Table(
        val name: String,
        val columns: String,
        val order: String,
    )

    private companion object {
        const val MANIFEST = "manifest"
        const val FORMAT = 1
        val TABLES =
            listOf(
                Table("events", "stream_id, version, type, data, occurred_on", "position"),
                Table("mcp_calls", "user_id, token_name, tool, called_at, error_code", "call_id"),
            )
    }
}
