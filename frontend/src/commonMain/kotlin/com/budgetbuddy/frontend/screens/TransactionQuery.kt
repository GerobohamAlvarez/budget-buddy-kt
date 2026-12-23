package com.budgetbuddy.frontend.screens

import io.ktor.http.Parameters
import io.ktor.http.formUrlEncode
import io.ktor.http.parseQueryString

import com.budgetbuddy.api.TransactionFilterDto
import com.budgetbuddy.frontend.Page

/** Filters and page of the list of transactions, kept in the address. A null [month] is every month. */
data class TransactionQuery(
    val month: String?,
    val accountId: String? = null,
    val categoryId: String? = null,
    val kind: String? = null,
    val text: String? = null,
    val status: String? = null,
    val origin: String? = null,
    val page: Int = 0,
) {
    fun toFilter() = TransactionFilterDto(month, accountId, categoryId, kind, text, status, origin)

    fun toPath(): String {
        val parameters =
            Parameters.build {
                append("month", month ?: ALL)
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
        private const val ALL = "all"

        /** The filters in [location]; without a month, the current one. */
        fun of(
            location: String,
            currentMonth: String,
        ): TransactionQuery {
            val parameters = parseQueryString(location.substringAfter('?', ""))
            return TransactionQuery(
                month = (parameters["month"] ?: currentMonth).takeIf { it != ALL },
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
