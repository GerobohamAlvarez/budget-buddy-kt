package com.budgetbuddy.frontend

import java.time.LocalDateTime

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
    override var installation: Installation? = null
    private val listeners = mutableListOf<(String) -> Unit>()

    override val http = HttpClient(MockEngine(server))

    override var location: String = ""

    override fun onLocationChange(listener: (String) -> Unit) {
        listeners += listener
    }

    private var onNew: () -> Unit = {}

    override fun onNewTransaction(listener: () -> Unit) {
        onNew = listener
    }

    /** The user asks for it next to the clock. */
    fun newTransaction() = onNew()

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

    /** What the user will choose. */
    var file: PickedFile? = null

    /** Files given to the user, by name. */
    val savedFiles = mutableMapOf<String, String>()

    override suspend fun pickFile(): PickedFile? = file

    override fun saveFile(
        name: String,
        text: String,
    ) {
        savedFiles[name] = text
    }

    var copied: String? = null

    override fun copy(text: String) {
        copied = text
    }

    override fun today(): String = "2026-12-23"

    /** The user is one hour ahead of UTC. */
    override fun localTime(instant: String): String =
        LocalDateTime
            .parse(instant.removeSuffix("Z"))
            .plusHours(1)
            .toString()
            .take(16)
}
