package com.budgetbuddy.frontend.i18n

/** `2026-02-03`, or null if there is no such day. */
fun isoDate(
    year: Int,
    month: Int,
    day: Int,
): String? {
    if (year !in 1900..2200 || month !in 1..12 || day !in 1..daysIn(year, month)) return null
    return "$year-${month.twoDigits()}-${day.twoDigits()}"
}

/** The month [count] months after `2026-12`, or before if it is negative. */
fun plusMonths(
    isoMonth: String,
    count: Int,
): String {
    val (year, month) = isoMonth.split('-').map { it.toInt() }
    val months = year * 12 + month - 1 + count
    return "${months / 12}-${(months % 12 + 1).twoDigits()}"
}

private fun daysIn(
    year: Int,
    month: Int,
): Int =
    when (month) {
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

private fun Int.twoDigits() = toString().padStart(2, '0')
