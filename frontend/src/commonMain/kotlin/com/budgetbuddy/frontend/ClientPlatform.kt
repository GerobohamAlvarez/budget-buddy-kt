package com.budgetbuddy.frontend

import io.ktor.client.HttpClient

/** A file of the user, with its content in base 64. */
class PickedFile(
    val name: String,
    val contentBase64: String,
)

/** What the app needs from where it runs: the browser, or a fake in tests. */
interface ClientPlatform {
    /** Only in the app installed in the computer. */
    val installation: Installation? get() = null

    /** Where the assistants of this computer connect. */
    val mcpUrl: String get() = "http://localhost:8080/mcp"

    val http: HttpClient

    /** Path after `#` in the address, as `/transactions?month=2026-12`. */
    var location: String

    /** Calls [listener] when the user changes the address (back, forward or by hand). */
    fun onLocationChange(listener: (String) -> Unit)

    /** Calls [listener] when the user wants to record something from outside the window. */
    fun onNewTransaction(listener: () -> Unit) = Unit

    fun read(key: String): String?

    /** Keeps [value] between visits; null removes it. */
    fun write(
        key: String,
        value: String?,
    )

    /** Lets the user choose a file; null if they give up. */
    suspend fun pickFile(): PickedFile?

    /** Gives [text] to the user as a file to download. */
    fun saveFile(
        name: String,
        text: String,
    )

    fun copy(text: String)

    /** Today in the user's time zone, as `2026-12-23`. */
    fun today(): String

    /** [instant], in UTC, in the user's time zone, as `2026-12-23T09:41`. */
    fun localTime(instant: String): String
}
