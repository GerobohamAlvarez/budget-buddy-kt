package com.budgetbuddy.frontend

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode

/** [ClientPlatform] for tests, with storage in memory and answers from [server]. */
class FakePlatform(
    vararg stored: Pair<String, String>,
    server: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = {
        respondError(HttpStatusCode.NotFound)
    },
) : ClientPlatform {
    val storage = mutableMapOf(*stored)
    private val listeners = mutableListOf<(String) -> Unit>()

    override val http = HttpClient(MockEngine(server))

    override var location: String = ""

    override fun onLocationChange(listener: (String) -> Unit) {
        listeners += listener
    }

    /** The user changes the address. */
    fun goTo(path: String) {
        location = path
        listeners.forEach { it(path) }
    }

    override fun read(key: String): String? = storage[key]

    override fun write(
        key: String,
        value: String?,
    ) {
        if (value == null) storage.remove(key) else storage[key] = value
    }

    override fun today(): String = "2026-12-23"
}
