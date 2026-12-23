package com.budgetbuddy.frontend

import io.ktor.client.HttpClient

/** What the app needs from where it runs: the browser, or a fake in tests. */
interface ClientPlatform {
    val http: HttpClient

    /** Path after `#` in the address, as `/transactions?month=2026-12`. */
    var location: String

    /** Calls [listener] when the user changes the address (back, forward or by hand). */
    fun onLocationChange(listener: (String) -> Unit)

    fun read(key: String): String?

    /** Keeps [value] between visits; null removes it. */
    fun write(
        key: String,
        value: String?,
    )

    /** Today in the user's time zone, as `2026-12-23`. */
    fun today(): String
}
