package com.budgetbuddy.budgeting.domain.policy

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** What is left to reach a goal, and how to get there in time. */
data class SavingsPlan(
    val targetMinor: Long,
    val savedMinor: Long,
    val dueOn: LocalDate,
    val today: LocalDate,
    val completed: Boolean = false,
) {
    val leftMinor: Long get() = (targetMinor - savedMinor).coerceAtLeast(0)

    /** Rounded down, so that 100 is only for a goal that is reached. */
    val percentage: Int get() = (savedMinor.coerceIn(0, targetMinor) * 100 / targetMinor).toInt()

    val status: SavingsStatus
        get() =
            when {
                completed -> SavingsStatus.COMPLETED
                leftMinor == 0L -> SavingsStatus.REACHED
                dueOn < today -> SavingsStatus.OVERDUE
                else -> SavingsStatus.IN_PROGRESS
            }

    /** What to save each month from now on, rounded up; the last month counts as one even if it is this one. */
    val monthlyMinor: Long
        get() {
            if (status != SavingsStatus.IN_PROGRESS) return 0
            val months = ChronoUnit.MONTHS.between(YearMonth.from(today), YearMonth.from(dueOn)).coerceAtLeast(1)
            return (leftMinor + months - 1) / months
        }
}

enum class SavingsStatus {
    IN_PROGRESS,
    REACHED,

    /** The day has passed without reaching it. */
    OVERDUE,

    /** The user is done with it, reached or not. */
    COMPLETED,
}
