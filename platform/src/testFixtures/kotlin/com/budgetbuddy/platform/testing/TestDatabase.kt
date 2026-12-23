package com.budgetbuddy.platform.testing

import java.sql.DriverManager
import java.util.concurrent.atomic.AtomicInteger

import org.testcontainers.postgresql.PostgreSQLContainer

import com.budgetbuddy.platform.database.Database

/**
 * Real Postgres for tests: one container for the whole run, and an empty, migrated database for each
 * call, copied from a template so it takes milliseconds.
 */
object TestDatabase {
    private const val TEMPLATE = "migrated"
    private val number = AtomicInteger()

    private val container =
        PostgreSQLContainer("postgres:18-alpine")
            .withTmpFs(mapOf("/var/lib/postgresql" to "rw"))
            .withCommand("postgres", "-c", "fsync=off", "-c", "full_page_writes=off", "-c", "max_connections=300")

    init {
        container.start()
        admin("CREATE DATABASE $TEMPLATE")
        connect(TEMPLATE).use { it.migrate() }
    }

    fun create(): Database {
        val name = "test_${number.incrementAndGet()}"
        admin("CREATE DATABASE $name TEMPLATE $TEMPLATE")
        return connect(name)
    }

    private fun url(database: String) = "jdbc:postgresql://${container.host}:${container.getMappedPort(5432)}/$database"

    private fun connect(database: String) =
        Database.connect(url(database), container.username, container.password, maxConnections = 4)

    private fun admin(sql: String) {
        DriverManager.getConnection(url(container.databaseName), container.username, container.password).use {
            it.createStatement().use { statement -> statement.execute(sql) }
        }
    }
}
