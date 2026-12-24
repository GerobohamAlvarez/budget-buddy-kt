package com.budgetbuddy.frontend.screens

import io.ktor.http.Parameters
import io.ktor.http.formUrlEncode
import io.ktor.http.parseQueryString

import com.budgetbuddy.api.TransactionFilterDto
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.i18n.Period

/** Filters and page of the list of transactions, kept in the address. */
data class TransactionQuery(
    val period: Period,
    val accountId: String? = null,
    val categoryId: String? = null,
    val kind: String? = null,
    val text: String? = null,
    val status: String? = null,
    val origin: String? = null,
    val page: Int = 0,
) {
    fun toFilter(today: String): TransactionFilterDto {
        val filter = TransactionFilterDto(null, accountId, categoryId, kind, text, status, origin)
        return when (period) {
            is Period.Month -> filter.copy(month = period.month)
            Period.All -> filter
            else -> filter.copy(from = period.from(today), to = period.to(today))
        }
    }

    fun toPath(): String {
        val parameters =
            Parameters.build {
                period.parameters().forEach { (name, value) -> append(name, value) }
                accountId?.let { append("account", it) }
                categoryId?.let { append("category", it) }
                kind?.let { append("kind", it) }
                text?.let { append("text", it) }
                status?.let { append("status", it) }
                origin?.let { append("origin", it) }
                if (page > 0) append("page", page.toString())
            }
        return "${Page.TRANSACTIONS.path}?${parameters.formUrlEncode()}"
    }

    companion object {
        /** The filters in [location]; without a period, the current month. */
        fun of(
            location: String,
            today: String,
        ): TransactionQuery {
            val parameters = parseQueryString(location.substringAfter('?', ""))
            return TransactionQuery(
                period = Period.of(parameters, today),
                accountId = parameters["account"],
                categoryId = parameters["category"],
                kind = parameters["kind"],
                text = parameters["text"],
                status = parameters["status"],
                origin = parameters["origin"],
                page = parameters["page"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            )
        }
    }
}
