package com.budgetbuddy.frontend.i18n

import io.ktor.http.Parameters

/** The days that a page shows, kept in its address. */
sealed interface Period {
    /** `2026-12`. */
    data class Month(
        val month: String,
    ) : Period

    /** From the first of January. */
    data object YearToDate : Period

    /** This month and the eleven before. */
    data object LastYear : Period

    data object All : Period

    /** Both days included. */
    data class Between(
        val from: String,
        val to: String,
    ) : Period {
        /** `2025` if it is that whole year. */
        val year: String? get() = from.take(4).takeIf { from == "$it-01-01" && to == "$it-12-31" }
    }

    /** Null is since the first day there is. */
    fun from(today: String): String? =
        when (this) {
            is Month -> "$month-01"
            YearToDate -> "${today.take(4)}-01-01"
            LastYear -> "${plusMonths(today.take(7), -11)}-01"
            All -> null
            is Between -> from
        }

    fun to(today: String): String =
        when (this) {
            is Month -> lastDayOf(month)
            is Between -> to
            else -> today
        }

    /**
     * The days to compare with: the same ones of the year before, or for other dates, as many just before. Of what has
     * not ended yet, only what has passed.
     */
    fun against(today: String): Pair<String, String>? {
        val from = from(today) ?: return null
        val end = minOf(to(today), today)
        if (end < from) return null
        val whole = from.endsWith("-01") && to(today) == lastDayOf(to(today).take(7))
        val months =
            when {
                this is Month -> 1
                this !is Between -> 12
                whole -> monthsBetween(from.take(7), to.take(7)) + 1
                else -> return plusDays(from, daysBetween(end, from) - 1) to plusDays(from, -1)
            }
        val ended = end == lastDayOf(end.take(7))
        val month = plusMonths(end.take(7), -months)
        val last = lastDayOf(month)
        return "${plusMonths(from.take(7), -months)}-01" to (if (ended) last else minOf(last, month + end.drop(7)))
    }

    /** The one [count] times after, or before; null if it does not go by months nor years. */
    fun step(count: Int): Period? =
        when (this) {
            is Month -> Month(plusMonths(month, count))
            is Between -> year?.let { yearOf(it.toInt() + count) }
            else -> null
        }

    /** As parameters of an address. */
    fun parameters(): List<Pair<String, String>> =
        when (this) {
            is Month -> listOf("month" to month)
            YearToDate -> listOf("period" to YEAR_TO_DATE)
            LastYear -> listOf("period" to LAST_YEAR)
            All -> listOf("month" to ALL)
            is Between -> listOf("from" to from, "to" to to)
        }

    companion object {
        private const val ALL = "all"
        private const val YEAR_TO_DATE = "year"
        private const val LAST_YEAR = "twelve"

        fun yearOf(year: Int) = Between("$year-01-01", "$year-12-31")

        /** What an address says; the current month if it says nothing, or something that is not a period. */
        fun of(
            parameters: Parameters,
            today: String,
        ): Period {
            val month = parameters["month"]
            val from = parameters["from"]?.takeIf(::isDate)
            val to = parameters["to"]?.takeIf(::isDate)
            return when {
                month == ALL -> All
                month != null && isDate("$month-01") -> Month(month)
                parameters["period"] == YEAR_TO_DATE -> YearToDate
                parameters["period"] == LAST_YEAR -> LastYear
                from != null && to != null && from <= to -> Between(from, to)
                else -> Month(today.take(7))
            }
        }

        private fun isDate(text: String): Boolean {
            val parts = text.split('-').map { it.toIntOrNull() ?: return false }
            return parts.size == 3 && isoDate(parts[0], parts[1], parts[2]) == text
        }
    }
}

fun monthsBetween(
    from: String,
    to: String,
): Int = generateSequence(from) { plusMonths(it, 1) }.takeWhile { it < to }.count()
