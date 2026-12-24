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

/** The last day of `2026-12`, as `2026-12-31`. */
fun lastDayOf(isoMonth: String): String {
    val (year, month) = isoMonth.split('-').map { it.toInt() }
    return "$isoMonth-${daysIn(year, month).twoDigits()}"
}

/** 0 for Monday, 6 for Sunday (Zeller's congruence). */
fun dayOfWeek(isoDate: String): Int {
    val (year, month, day) = isoDate.split('-').map { it.toInt() }
    val shiftedYear = if (month < 3) year - 1 else year
    val shiftedMonth = if (month < 3) month + 12 else month
    val fromSaturday =
        day + 13 * (shiftedMonth + 1) / 5 + shiftedYear + shiftedYear / 4 - shiftedYear / 100 + shiftedYear / 400
    return (fromSaturday + 5) % 7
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

/** The days of the week from the first one of the user, `monday`, `saturday` or `sunday`; 0 is Monday. */
fun weekFrom(firstDayOfWeek: String): List<Int> {
    val first =
        when (firstDayOfWeek) {
            "saturday" -> 5
            "sunday" -> 6
            else -> 0
        }
    return List(7) { (first + it) % 7 }
}

/** The days of `2026-12` in weeks of seven, with null where a week has days of another month. */
fun calendarWeeks(
    isoMonth: String,
    firstDayOfWeek: String,
): List<List<String?>> {
    val before = weekFrom(firstDayOfWeek).indexOf(dayOfWeek("$isoMonth-01"))
    val days = (1..lastDayOf(isoMonth).takeLast(2).toInt()).map { "$isoMonth-${it.twoDigits()}" }
    return (List(before) { null } + days).chunked(7).map { week -> week + List(7 - week.size) { null } }
}

/** The days from [from] to [to], negative if it is before. */
fun daysBetween(
    from: String,
    to: String,
): Int = dayNumber(to) - dayNumber(from)

/** The day [count] days after `2026-12-23`, or before if it is negative. */
fun plusDays(
    isoDate: String,
    count: Int,
): String {
    var month = isoDate.take(7)
    var day = isoDate.takeLast(2).toInt() + count
    while (day < 1) {
        month = plusMonths(month, -1)
        day += lastDayOf(month).takeLast(2).toInt()
    }
    while (day > lastDayOf(month).takeLast(2).toInt()) {
        day -= lastDayOf(month).takeLast(2).toInt()
        month = plusMonths(month, 1)
    }
    return "$month-${day.twoDigits()}"
}

/** How many months there are from [from] to [to], both included: half of the days of a month is half a month. */
fun monthsIn(
    from: String,
    to: String,
): Double =
    generateSequence(from.take(7)) { plusMonths(it, 1) }.takeWhile { it <= to.take(7) }.sumOf { month ->
        val last = lastDayOf(month)
        (daysBetween(maxOf(from, "$month-01"), minOf(to, last)) + 1) / last.takeLast(2).toDouble()
    }

/** Counts the days one after another, from a day that does not matter. */
private fun dayNumber(isoDate: String): Int {
    val (year, month, day) = isoDate.split('-').map { it.toInt() }
    val before = year - 1
    return before * 365 + before / 4 - before / 100 + before / 400 + (1 until month).sumOf { daysIn(year, it) } + day
}
