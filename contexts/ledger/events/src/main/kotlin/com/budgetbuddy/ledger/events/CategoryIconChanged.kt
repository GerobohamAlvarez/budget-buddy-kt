package com.budgetbuddy.ledger.events

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.UserId

@Serializable
@SerialName("ledger.CategoryIconChanged.v1")
data class CategoryIconChanged(
    @Contextual override val categoryId: CategoryId,
    @Contextual override val userId: UserId,
    val icon: CategoryIcon,
) : CategoryEvent
