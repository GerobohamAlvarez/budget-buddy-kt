package com.budgetbuddy.budgeting.events

import java.time.LocalDate
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

/** The user is done with the goal, reached or not. [saved] is what there was that day: spending it later is fine. */
@Serializable
@SerialName("budgeting.SavingsGoalCompleted.v1")
data class SavingsGoalCompleted(
    @Contextual override val savingsGoalId: SavingsGoalId,
    @Contextual override val userId: UserId,
    @Contextual val completedOn: LocalDate,
    @Contextual val saved: Money,
) : SavingsGoalEvent
