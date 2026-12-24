package com.budgetbuddy.desktop

import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.TimeUnit

import org.slf4j.LoggerFactory

/** The Postgres that comes with the app. It only listens to this computer, with a password and in a free port. */
class LocalPostgres(
    private val programs: File,
    private val data: File,
    private val logs: File,
    private val password: String,
) {
    /** It keeps its port when it starts again, so whoever was using it finds it. */
    private var lastPort: Int? = null

    /** Starts it, and creates the database the first time. Returns its address. */
    fun start(): String {
        logs.mkdirs()
        if (!data.exists()) create()
        val port = lastPort ?: ServerSocket(0, 1, InetAddress.getByName(HOST)).use { it.localPort }
        // Left by a computer that was switched off, or by an app that ended badly.
        if (File(data, "postmaster.pid").exists()) stop()
        val options = "-p $port -c listen_addresses=$HOST -c max_connections=20 -c shared_buffers=64MB"
        val log = File(logs, "postgres.log")
        if (log.length() > MAX_LOG_BYTES) log.delete()
        val exit = run("pg_ctl", "start", "-w", "-t", "60", "-D", data.path, "-l", log.path, "-o", options)
        check(exit == 0) { "Postgres does not start; see $logs" }
        lastPort = port
        return "jdbc:postgresql://$HOST:$port/postgres"
    }

    /** Its programs may be gone, if a new version is being installed: then it ends as if the power went off. */
    fun stop() {
        try {
            run("pg_ctl", "stop", "-w", "-m", "fast", "-D", data.path)
        } catch (failure: IOException) {
            LoggerFactory.getLogger("desktop").warn("Postgres is ended without asking it", failure)
            end()
        }
    }

    fun isRunning(): Boolean = process() != null

    private fun end() {
        val process = process() ?: return
        process.destroyForcibly()
        process.onExit().get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
    }

    /** Null if it is not running. Its number may be of another program by now, so its path is looked at. */
    private fun process(): ProcessHandle? {
        val number =
            try {
                File(data, "postmaster.pid").useLines { it.first().trim().toLong() }
            } catch (_: IOException) {
                return null
            }
        val process = ProcessHandle.of(number).orElse(null) ?: return null
        val program = process.info().command().orElse(null) ?: return null
        return process.takeIf { File(program).name == "postgres.exe" && it.isAlive }
    }

    /** In another folder until it is whole, so one that was interrupted is not taken for good. */
    private fun create() {
        val unfinished = File(data.path + ".new")
        unfinished.deleteRecursively()
        val passwordFile = File.createTempFile("budget-buddy", null)
        try {
            passwordFile.writeText(password)
            val exit =
                run(
                    "initdb",
                    "--pgdata=${unfinished.path}",
                    "--username=$USER",
                    "--pwfile=${passwordFile.path}",
                    "--auth=scram-sha-256",
                    "--encoding=UTF8",
                    "--locale=C",
                    "--locale-provider=builtin",
                    "--builtin-locale=C.UTF-8",
                )
            check(exit == 0) { "The database cannot be created; see $logs" }
        } finally {
            passwordFile.delete()
        }
        check(unfinished.renameTo(data)) { "$unfinished cannot be renamed" }
    }

    /** Its output goes to a file: with a pipe it would not end while the server it starts is running. */
    private fun run(
        program: String,
        vararg arguments: String,
    ): Int {
        val process =
            ProcessBuilder(File(programs, "bin/$program.exe").path, *arguments)
                .redirectErrorStream(true)
                .redirectOutput(File(logs, "$program.log"))
                .start()
        check(process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) { "$program does not end" }
        return process.exitValue()
    }

    companion object {
        const val USER = "budgetbuddy"
        private const val HOST = "127.0.0.1"
        private const val TIMEOUT_SECONDS = 120L
        private const val MAX_LOG_BYTES = 5_000_000L

        /** The programs that the installer puts next to the app. */
        fun installed(): File = File(System.getProperty("compose.application.resources.dir"), "postgres")
    }
}
