package com.budgetbuddy.identity.events

import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.ValueObject

/**
 * What the transactions do not say about the life of a user; null is not said. Amounts are in the minor unit of the
 * base currency, and [debtInterest] in hundredths of a percent. Assistants see it only if [shared].
 */
@Serializable
data class AboutUser(
    val people: Int? = null,
    val dependents: Int? = null,
    val housing: Housing? = null,
    val work: Work? = null,
    val debtMinor: Long? = null,
    val debtMonthlyMinor: Long? = null,
    val debtInterest: Int? = null,
    /** How many months of expenses the user wants to have put by. */
    val cushionMonths: Int? = null,
    val note: String = "",
    val shared: Boolean = false,
) : ValueObject

enum class Housing : ValueObject {
    RENT,
    MORTGAGE,
    OWNED,
    WITH_OTHERS,
}

enum class Work : ValueObject {
    PERMANENT,
    TEMPORARY,
    SELF_EMPLOYED,
    STUDENT,
    UNEMPLOYED,
    RETIRED,
}
