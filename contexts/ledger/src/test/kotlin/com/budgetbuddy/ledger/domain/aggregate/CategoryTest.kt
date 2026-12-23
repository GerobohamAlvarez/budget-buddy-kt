package com.budgetbuddy.ledger.domain.aggregate

import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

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
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse
import com.budgetbuddy.sharedkernel.testing.AggregateTest

class CategoryTest : AggregateTest<Category, CategoryEvent>(Category::rebuild) {
    private val id = CategoryId("food")
    private val ana = UserId("ana")
    private val created =
        CategoryCreated(id, ana, "Food", TransactionKind.EXPENSE, Color("#1F5AA6"), CategoryIcon.OTHER)

    private fun create(
        name: String = "Food",
        color: String = "#1f5aa6",
    ) = Category.create(id, ana, name, TransactionKind.EXPENSE, color)

    @Test
    fun `creates a category`() = creating { create().getOrElse { error("$it") } }.thenEvents(created)

    @Test
    fun `rejects a bad name and a bad colour`() {
        assertEquals(Outcome.Failure(CategoryError.InvalidName), create(name = " "))
        assertEquals(Outcome.Failure(CategoryError.InvalidColor), create(color = "red"))
    }

    @Test
    fun `is deleted once`() {
        val deleted = CategoryDeleted(id, ana)
        given(created).`when` { it.delete() }.thenEvents(deleted)
        given(created, deleted).`when` { it.delete() }.thenNoEvents()
    }

    @Test
    fun `renames it, only if the name changes`() {
        given(created).`when` { it.rename("Meals") }.thenEvents(CategoryRenamed(id, ana, "Meals"))
        given(created).`when` { it.rename("Food") }.thenNoEvents()
        given(created).`when` { it.rename("") }.thenFailure(CategoryError.InvalidName)
    }

    @Test
    fun `changes its icon, only if it is another`() {
        val changed = CategoryIconChanged(id, ana, CategoryIcon.FOOD)
        given(created).`when` { it.changeIcon(CategoryIcon.FOOD) }.thenEvents(changed)
        given(created, changed).`when` { it.changeIcon(CategoryIcon.FOOD) }.thenNoEvents()
        given(created.copy(icon = null)).`when` { it.changeIcon(CategoryIcon.FOOD) }.thenEvents(changed)
    }

    @Test
    fun `changes its colour, only if it is another`() {
        given(created)
            .`when` { it.changeColor("#000000") }
            .thenEvents(CategoryColorChanged(id, ana, Color("#000000")))
        given(created).`when` { it.changeColor("#1F5AA6") }.thenNoEvents()
        given(created).`when` { it.changeColor("#12") }.thenFailure(CategoryError.InvalidColor)
    }
}
