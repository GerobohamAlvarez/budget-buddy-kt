package com.budgetbuddy.app.http

import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * Slows down who guesses the password of an email: after [FREE_ATTEMPTS] wrong ones in a row there is a wait, longer each
 * time. An email that is not registered is treated the same, so this does not reveal which ones are.
 */
class LoginThrottle(
    private val clock: Clock,
) {
    private class Failures(
        val count: Int,
        val blockedUntil: Instant,
        val last: Instant,
    )

    /** The oldest first. */
    private val failures = LinkedHashMap<String, Failures>()

    /** How long to wait, or null if it may try now. It counts as wrong until [succeeded], so many at once count too. */
    @Synchronized
    fun attempt(email: String): Duration? {
        val now = clock.instant()
        val key = key(email)
        val before = failures[key]?.takeIf { it.last.plus(FORGOTTEN_AFTER) > now }
        if (before != null && before.blockedUntil > now) return Duration.between(now, before.blockedUntil)
        val count = (before?.count ?: 0) + 1
        failures.remove(key)
        failures[key] = Failures(count, now.plus(waitAfter(count)), now)
        if (failures.size > MAX_EMAILS) failures.remove(failures.keys.first())
        return null
    }

    @Synchronized
    fun succeeded(email: String) {
        failures.remove(key(email))
    }

    private fun waitAfter(count: Int): Duration {
        if (count < FREE_ATTEMPTS) return Duration.ZERO
        val doubled = FIRST_WAIT.multipliedBy(1L shl (count - FREE_ATTEMPTS).coerceAtMost(MAX_DOUBLINGS))
        return minOf(doubled, LONGEST_WAIT)
    }

    private fun key(email: String) = email.trim().lowercase().take(MAX_KEY_LENGTH)

    companion object {
        const val FREE_ATTEMPTS = 5
        val FIRST_WAIT: Duration = Duration.ofMinutes(1)
        val LONGEST_WAIT: Duration = Duration.ofMinutes(15)
        private val FORGOTTEN_AFTER: Duration = Duration.ofHours(1)
        private const val MAX_DOUBLINGS = 10
        private const val MAX_EMAILS = 10_000
        private const val MAX_KEY_LENGTH = 254
    }
}
