@file:OptIn(ExperimentalWasmJsInterop::class)

package com.budgetbuddy.frontend

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js

/** [ClientPlatform] of the web app: the address, the local storage and the clock of the browser. */
object BrowserPlatform : ClientPlatform {
    override val http = HttpClient(Js)

    override var location: String
        get() = readHash().removePrefix("#")
        set(value) = writeHash(value)

    override fun onLocationChange(listener: (String) -> Unit) = listenToHash { listener(location) }

    override fun read(key: String): String? = readStorage(key)

    override fun write(
        key: String,
        value: String?,
    ) = if (value == null) removeStorage(key) else writeStorage(key, value)

    override fun today(): String = localDate()
}

private fun readHash(): String = js("window.location.hash")

private fun writeHash(value: String): Unit = js("{ window.location.hash = value; }")

private fun listenToHash(listener: () -> Unit): Unit = js("window.addEventListener('hashchange', () => listener())")

private fun readStorage(key: String): String? = js("window.localStorage.getItem(key)")

private fun writeStorage(
    key: String,
    value: String,
): Unit = js("window.localStorage.setItem(key, value)")

private fun removeStorage(key: String): Unit = js("window.localStorage.removeItem(key)")

private fun localDate(): String =
    js(
        "(() => { const d = new Date(); const p = n => String(n).padStart(2, '0'); " +
            "return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()); })()",
    )
