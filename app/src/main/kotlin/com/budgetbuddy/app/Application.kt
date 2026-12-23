package com.budgetbuddy.app

import java.time.Clock
import kotlinx.coroutines.runBlocking

import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import org.slf4j.LoggerFactory

import com.budgetbuddy.app.http.budgetBuddyApi
import com.budgetbuddy.platform.database.Database

/** Starts the backend with the configuration of the environment. */
fun main() {
    val config = AppConfig.fromEnvironment(System.getenv())
    val settings = checkNotNull(config.database)
    val database = Database.connect(settings.url, settings.user, settings.password)
    database.migrate()
    val backend = Backend(config, database, Clock.systemDefaultZone())
    val rebuilt = runBlocking { backend.start() }
    if (rebuilt.isNotEmpty()) LoggerFactory.getLogger("startup").info("Rebuilt read models: {}", rebuilt)
    embeddedServer(Netty, port = config.port) {
        budgetBuddyApi(backend)
        backend.dailyJob.start(this)
    }.start(wait = true)
}
