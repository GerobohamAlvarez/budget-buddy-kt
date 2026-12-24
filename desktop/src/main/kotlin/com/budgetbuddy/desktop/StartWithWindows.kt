package com.budgetbuddy.desktop

import java.util.concurrent.TimeUnit

/** The entry of the user in the programs that Windows opens when they sign in. Only for the installed app. */
object StartWithWindows {
    private const val KEY = """HKCU\Software\Microsoft\Windows\CurrentVersion\Run"""
    private const val NAME = "Budget Buddy"
    private const val TIMEOUT_SECONDS = 10L

    /** The program of the installer; null while developing. */
    private val program: String? = System.getProperty("jpackage.app-path")

    val isPossible: Boolean get() = program != null

    val isOn: Boolean get() = reg("query", KEY, "/v", NAME)

    fun change(on: Boolean) {
        val done =
            if (on) {
                reg("add", KEY, "/v", NAME, "/t", "REG_SZ", "/d", "\\\"$program\\\" $HIDDEN", "/f")
            } else {
                reg("delete", KEY, "/v", NAME, "/f")
            }
        check(done) { "Windows does not let change its start" }
    }

    private fun reg(vararg arguments: String): Boolean {
        val process =
            ProcessBuilder("reg", *arguments)
                .redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .start()
        return process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS) && process.exitValue() == 0
    }
}
