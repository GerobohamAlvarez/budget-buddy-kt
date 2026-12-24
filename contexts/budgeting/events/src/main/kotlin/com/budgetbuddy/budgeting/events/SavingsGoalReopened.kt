package com.budgetbuddy.budgeting.events

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.UserId

/** A completed goal goes on as it was. */
@Serializable
@SerialName("budgeting.SavingsGoalReopened.v1")
data class SavingsGoalReopened(
    @Contextual override val savingsGoalId: SavingsGoalId,
    @Contextual override val userId: UserId,
) : SavingsGoalEvent
