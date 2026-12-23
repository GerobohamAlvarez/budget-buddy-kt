package com.budgetbuddy.platform.job

import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

import org.slf4j.LoggerFactory

/**
 * Runs [task] when the application starts and once each new day of [clock].
 * A failure is logged and tried again at the next check.
 */
class DailyJob(
    private val name: String,
    private val clock: Clock,
    private val checkEvery: Duration = Duration.ofMinutes(15),
    private val task: suspend () -> Unit,
) {
    private val log = LoggerFactory.getLogger(DailyJob::class.java)

    fun start(scope: CoroutineScope): Job =
        scope.launch {
            var lastDay: LocalDate? = null
            // Checks often instead of waiting until midnight: the computer may sleep meanwhile.
            while (isActive) {
                val today = LocalDate.now(clock)
                if (today != lastDay && ranWell()) lastDay = today
                delay(checkEvery.toMillis())
            }
        }

    private suspend fun ranWell(): Boolean =
        try {
            task()
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            log.error("Job {} failed", name, failure)
            false
        }
}
