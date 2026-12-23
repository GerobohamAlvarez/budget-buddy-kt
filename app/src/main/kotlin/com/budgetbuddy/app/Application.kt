package com.budgetbuddy.app

import java.time.Clock

import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty

import com.budgetbuddy.app.http.budgetBuddyApi

/** Starts the backend with the configuration of the environment. */
fun main() {
    val config = AppConfig.fromEnvironment(System.getenv())
    val backend = Backend(config, Clock.systemUTC())
    embeddedServer(Netty, port = config.port) { budgetBuddyApi(backend) }.start(wait = true)
}
