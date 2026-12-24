package com.budgetbuddy.platform.database

import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.SQLException
import javax.sql.DataSource
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway

/**
 * Access to Postgres. [transaction] joins the transaction of the caller if there is one, so a command,
 * its events and the read models that follow are saved together or not at all.
 */
class Database(
    private val dataSource: DataSource,
) : AutoCloseable {
    suspend fun <T> transaction(block: suspend (Connection) -> T): T {
        val current = currentCoroutineContext()[CurrentTransaction.Key]
        if (current != null) return block(current.connection)
        return withContext(Dispatchers.IO) {
            dataSource.connection.use { connection ->
                connection.autoCommit = false
                try {
                    val result = withContext(CurrentTransaction(connection)) { block(connection) }
                    connection.commit()
                    result
                } catch (failure: Throwable) {
                    connection.rollback()
                    throw failure
                }
            }
        }
    }

    /** Runs [sql] and returns the number of affected rows. */
    suspend fun execute(
        sql: String,
        vararg parameters: Any?,
    ): Int = transaction { it.prepare(sql, parameters).use(PreparedStatement::executeUpdate) }

    suspend fun <T> query(
        sql: String,
        vararg parameters: Any?,
        read: (ResultSet) -> T,
    ): List<T> =
        transaction { connection ->
            connection.prepare(sql, parameters).use { statement ->
                statement.executeQuery().use { rows ->
                    buildList { while (rows.next()) add(read(rows)) }
                }
            }
        }

    /** Creates or updates the tables. */
    fun migrate() {
        Flyway
            .configure()
            .dataSource(dataSource)
            .load()
            .migrate()
    }

    override fun close() {
        (dataSource as? AutoCloseable)?.close()
    }

    private fun Connection.prepare(
        sql: String,
        parameters: Array<out Any?>,
    ): PreparedStatement {
        val statement = prepareStatement(sql)
        try {
            parameters.forEachIndexed { index, value -> statement.setObject(index + 1, value) }
        } catch (failure: SQLException) {
            statement.close()
            throw failure
        }
        return statement
    }

    private class CurrentTransaction(
        val connection: Connection,
    ) : CoroutineContext.Element {
        override val key: CoroutineContext.Key<*> get() = Key

        companion object Key : CoroutineContext.Key<CurrentTransaction>
    }

    companion object {
        fun connect(
            url: String,
            user: String,
            password: String,
            maxConnections: Int = 10,
            waitMs: Long = 30_000,
        ): Database {
            val config = HikariConfig()
            config.jdbcUrl = url
            config.username = user
            config.password = password
            config.maximumPoolSize = maxConnections
            config.connectionTimeout = waitMs
            return Database(HikariDataSource(config))
        }
    }
}
