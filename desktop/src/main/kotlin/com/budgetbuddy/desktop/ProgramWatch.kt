package com.budgetbuddy.desktop

import java.io.File
import java.io.IOException

/**
 * Tells if an installer has put another version in the place of this one, which is still running. Windows does not close
 * the app, and takes its Postgres away. [settings] is the file that the installer writes next to the program; null while
 * developing.
 */
class ProgramWatch(
    private val settings: File?,
) {
    private val atStart = content()

    fun wasReplaced(): Boolean = atStart != null && content() != atStart

    private fun content(): String? =
        try {
            settings?.readText()
        } catch (_: IOException) {
            null
        }

    companion object {
        fun ofInstalled(): ProgramWatch {
            val program = System.getProperty("jpackage.app-path")?.let(::File)
            return ProgramWatch(program?.let { File(it.parentFile, "app/${it.nameWithoutExtension}.cfg") })
        }
    }
}
