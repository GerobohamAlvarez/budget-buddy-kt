package com.budgetbuddy.app

import java.io.File
import java.time.Clock
import kotlinx.coroutines.runBlocking

import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import org.slf4j.LoggerFactory

import com.budgetbuddy.app.http.budgetBuddyApi
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.platform.database.DatabaseBackup
import com.budgetbuddy.platform.job.DailyJob

/** Starts the backend with the configuration of the environment. With `backup <file>` it only writes a backup. */
fun main(args: Array<String>) {
    val config = AppConfig.fromEnvironment(System.getenv())
    val settings = checkNotNull(config.database)
    val database = Database.connect(settings.url, settings.user, settings.password)
    if (args.firstOrNull() == "backup") {
        database.use { File(args[1]).outputStream().use { file -> runBlocking { DatabaseBackup(it).write(file) } } }
        return
    }
    database.migrate()
    val backend = Backend(config, database, Clock.systemDefaultZone())
    val rebuilt = runBlocking { backend.start() }
    if (rebuilt.isNotEmpty()) LoggerFactory.getLogger("startup").info("Rebuilt read models: {}", rebuilt)
    budgetBuddyServer(backend).start(wait = true)
}

/** The HTTP server of [backend], that also runs its daily job and [moreJobs]. */
fun budgetBuddyServer(
    backend: Backend,
    host: String = "0.0.0.0",
    moreJobs: List<DailyJob> = emptyList(),
): EmbeddedServer<*, *> =
    embeddedServer(Netty, port = backend.config.port, host = host) {
        budgetBuddyApi(backend)
        (moreJobs + backend.dailyJob).forEach { it.start(this) }
    }
