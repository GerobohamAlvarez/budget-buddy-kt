package com.budgetbuddy.ledger.events

import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.ValueObject

/**
 * A line of the statement of [accountId] as the bank gave it. An imported movement keeps it, so the line is known
 * even after the movement is edited or deleted. [signedMinor] is negative if it subtracts.
 */
@Serializable
data class StatementLine(
    @Contextual val accountId: AccountId,
    @Contextual val date: LocalDate,
    val signedMinor: Long,
    val description: String,
) : ValueObject
