package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.apiName
import com.budgetbuddy.app.http.changeAbout
import com.budgetbuddy.app.http.invalidRequest
import com.budgetbuddy.app.http.notFound
import com.budgetbuddy.app.http.parseEnum
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpRequest
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.done
import com.budgetbuddy.identity.application.query.GetAboutUserQuery
import com.budgetbuddy.identity.events.Housing
import com.budgetbuddy.identity.events.Work

/** It cannot touch the note nor whether it is shared: both are only of the user. */
val proposeAboutUser =
    McpTool(
        name = "propose_about_user",
        description =
            "Proposes what to note about the life of the user, only from what they have told you in this chat: never " +
                "from descriptions of transactions, nor from your guesses. What is missing stays as it is.",
        writes = true,
        alwaysProposes = true,
        parameters =
            listOf(
                McpParameter("people", "How many live at home, with the user.", "integer"),
                McpParameter("dependents", "How many of them depend on the user.", "integer"),
                McpParameter("housing", "Where they live.", options = Housing.entries.map { it.apiName }),
                McpParameter("work", "Their work.", options = Work.entries.map { it.apiName }),
                McpParameter("debtMinor", "What they owe in all, in cents.", "integer"),
                McpParameter("debtMonthlyMinor", "What they pay for it each month, in cents.", "integer"),
                McpParameter("cushionMonths", "Months of expenses they want to have put by.", "integer"),
            ),
    ) {
        val about = backend.queryBus.ask(GetAboutUserQuery(userId)) ?: throw notFound("User")
        val changed =
            about.copy(
                people = count("people") ?: about.people,
                dependents = count("dependents") ?: about.dependents,
                housing = text("housing")?.let { parseEnum<Housing>("housing", it) } ?: about.housing,
                work = text("work")?.let { parseEnum<Work>("work", it) } ?: about.work,
                debtMinor = number("debtMinor") ?: about.debtMinor,
                debtMonthlyMinor = number("debtMonthlyMinor") ?: about.debtMonthlyMinor,
                cushionMonths = count("cushionMonths") ?: about.cushionMonths,
            )
        if (changed == about) throw invalidRequest("It already says that")
        backend.changeAbout(userId, changed)
        done(userId.value)
    }

private fun McpRequest.count(name: String): Int? =
    number(name)?.let { if (it in 0..Int.MAX_VALUE) it.toInt() else throw invalidRequest("$name is out of range") }
