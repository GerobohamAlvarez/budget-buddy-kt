package com.budgetbuddy.ledger.domain.aggregate

import com.budgetbuddy.ledger.domain.policy.Names
import com.budgetbuddy.ledger.events.CategoryColorChanged
import com.budgetbuddy.ledger.events.CategoryCreated
import com.budgetbuddy.ledger.events.CategoryDeleted
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.CategoryIcon
import com.budgetbuddy.ledger.events.CategoryIconChanged
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.CategoryRenamed
import com.budgetbuddy.ledger.events.Color
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
// kordon:imports

/** What a user spends on, or earns from. Its kind never changes. */
class Category private constructor() : AggregateRoot<CategoryId, CategoryEvent>() {
    override lateinit var id: CategoryId
        private set
    lateinit var userId: UserId
        private set
    lateinit var kind: TransactionKind
        private set
    var isDeleted = false
        private set
    private lateinit var name: String
    private var color: Color? = null
    private var icon: CategoryIcon? = null

    companion object {
        fun create(
            id: CategoryId,
            userId: UserId,
            name: String,
            kind: TransactionKind,
            color: String,
            icon: CategoryIcon = CategoryIcon.OTHER,
        ): Outcome<CategoryError, Category> {
            val validName = Names.valid(name) ?: return Outcome.Failure(CategoryError.InvalidName)
            val validColor = colorOf(color) ?: return Outcome.Failure(CategoryError.InvalidColor)
            val category = Category()
            category.record(CategoryCreated(id, userId, validName, kind, validColor, icon))
            return Outcome.Success(category)
        }

        fun rebuild(history: List<CategoryEvent>): Category {
            val category = Category()
            category.loadFromHistory(history)
            return category
        }

        private val COLOR = Regex("#[0-9A-F]{6}")

        private fun colorOf(typed: String): Color? = typed.uppercase().takeIf { COLOR.matches(it) }?.let { Color(it) }
    }

    fun rename(newName: String): Outcome<CategoryError, Unit> {
        val validName = Names.valid(newName) ?: return Outcome.Failure(CategoryError.InvalidName)
        if (validName != name) record(CategoryRenamed(id, userId, validName))
        return Outcome.Success(Unit)
    }

    fun changeColor(newColor: String): Outcome<CategoryError, Unit> {
        val validColor = colorOf(newColor) ?: return Outcome.Failure(CategoryError.InvalidColor)
        if (validColor != color) record(CategoryColorChanged(id, userId, validColor))
        return Outcome.Success(Unit)
    }

    fun changeIcon(newIcon: CategoryIcon) {
        if (newIcon != icon) record(CategoryIconChanged(id, userId, newIcon))
    }

    fun delete() {
        if (!isDeleted) record(CategoryDeleted(id, userId))
    }

    override fun apply(event: CategoryEvent) {
        when (event) {
            is CategoryCreated -> {
                id = event.categoryId
                userId = event.userId
                kind = event.kind
                name = event.name
                color = event.color
                icon = event.icon
            }

            is CategoryRenamed -> {
                name = event.name
            }

            is CategoryColorChanged -> {
                color = event.color
            }

            is CategoryDeleted -> {
                isDeleted = true
            }

            is CategoryIconChanged -> {
                icon = event.icon
            }
            // kordon:apply
        }
    }
}
