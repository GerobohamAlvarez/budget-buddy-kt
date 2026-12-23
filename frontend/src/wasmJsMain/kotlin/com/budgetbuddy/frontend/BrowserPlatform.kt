@file:OptIn(ExperimentalWasmJsInterop::class)

package com.budgetbuddy.frontend

import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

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

    override suspend fun pickFile(): PickedFile? =
        suspendCoroutine { continuation ->
            chooseFile { name, content ->
                continuation.resume(if (name != null && content != null) PickedFile(name, content) else null)
            }
        }

    override fun saveFile(
        name: String,
        text: String,
    ) = download(name, text)

    override fun copy(text: String) = writeClipboard(text)

    override fun today(): String = localTime(now()).take(10)

    override fun localTime(instant: String): String = localTimeOf(instant)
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

/** The input stays in the page, hidden, until there is an answer: some browsers forget one that is not in it. */
private fun chooseFile(done: (String?, String?) -> Unit): Unit =
    js(
        """{
        const input = document.createElement('input');
        input.type = 'file';
        input.id = 'file-picker';
        input.accept = '.csv,.txt,text/csv';
        input.style.display = 'none';
        const finish = (name, content) => { input.remove(); done(name, content); };
        input.addEventListener('cancel', () => finish(null, null));
        input.addEventListener('change', () => {
            const file = input.files[0];
            const reader = new FileReader();
            reader.onload = () => finish(file.name, reader.result.substring(reader.result.indexOf(',') + 1));
            reader.onerror = () => finish(null, null);
            reader.readAsDataURL(file);
        });
        document.querySelectorAll('#file-picker').forEach(old => old.remove());
        document.body.appendChild(input);
        input.click();
        }""",
    )

/** With a byte order mark, so spreadsheets know it is UTF-8. */
private fun download(
    name: String,
    text: String,
): Unit =
    js(
        """{
        const mark = String.fromCharCode(0xFEFF);
        const blob = new Blob([text.startsWith(mark) ? text : mark + text], { type: 'text/csv;charset=utf-8' });
        const link = document.createElement('a');
        link.href = URL.createObjectURL(blob);
        link.download = name;
        link.click();
        setTimeout(() => URL.revokeObjectURL(link.href), 10000);
        }""",
    )

private fun writeClipboard(text: String): Unit = js("{ window.navigator.clipboard?.writeText(text); }")

private fun now(): String = js("new Date().toISOString()")

private fun localTimeOf(instant: String): String =
    js(
        "(() => { const d = new Date(instant); const p = n => String(n).padStart(2, '0'); " +
            "return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + 'T' + p(d.getHours()) + ':' + p(d.getMinutes()); })()",
    )
