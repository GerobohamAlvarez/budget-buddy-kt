package com.budgetbuddy.ledger.events

import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.ValueObject

/** Events of `Category`. */
@Serializable
sealed interface CategoryEvent : DomainEvent {
    val categoryId: CategoryId
    val userId: UserId
}

/** [icon] is null in the categories created before there were icons. */
@Serializable
@SerialName("ledger.CategoryCreated.v1")
data class CategoryCreated(
    @Contextual override val categoryId: CategoryId,
    @Contextual override val userId: UserId,
    val name: String,
    val kind: TransactionKind,
    val color: Color,
    val icon: CategoryIcon? = null,
) : CategoryEvent

@Serializable
@SerialName("ledger.CategoryRenamed.v1")
data class CategoryRenamed(
    @Contextual override val categoryId: CategoryId,
    @Contextual override val userId: UserId,
    val name: String,
) : CategoryEvent

@Serializable
@SerialName("ledger.CategoryColorChanged.v1")
data class CategoryColorChanged(
    @Contextual override val categoryId: CategoryId,
    @Contextual override val userId: UserId,
    val color: Color,
) : CategoryEvent

/** Nothing uses the category any more: what did was moved to another one. */
@Serializable
@SerialName("ledger.CategoryDeleted.v1")
data class CategoryDeleted(
    @Contextual override val categoryId: CategoryId,
    @Contextual override val userId: UserId,
) : CategoryEvent

enum class TransactionKind : ValueObject {
    EXPENSE,
    INCOME,
}

/** Colour as `#1F5AA6`. */
@Serializable
@JvmInline
value class Color(
    val hex: String,
) : ValueObject {
    init {
        require(hex.length == 7 && hex.startsWith('#')) { "Not a colour: $hex" }
    }
}
