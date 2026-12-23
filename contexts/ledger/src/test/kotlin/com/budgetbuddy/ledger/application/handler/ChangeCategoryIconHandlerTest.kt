package com.budgetbuddy.ledger.application.handler

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.application.command.ChangeCategoryIconCommand
import com.budgetbuddy.ledger.domain.aggregate.CategoryError
import com.budgetbuddy.ledger.events.CategoryCreated
import com.budgetbuddy.ledger.events.CategoryIcon
import com.budgetbuddy.ledger.events.CategoryIconChanged
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.Color
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.infrastructure.persistence.EventSourcedCategoryRepository
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.CommandHandlerTest

class ChangeCategoryIconHandlerTest : CommandHandlerTest() {
    private val handler = ChangeCategoryIconHandler(EventSourcedCategoryRepository(eventStore))
    private val food = CategoryId("food")
    private val ana = UserId("ana")

    @Test
    fun `only its owner changes the icon`() =
        test {
            givenStored(
                "category-food",
                CategoryCreated(food, ana, "Food", TransactionKind.EXPENSE, Color("#000000")),
            )
            assertFailure(
                CategoryError.NotFound,
                handler.handle(ChangeCategoryIconCommand(food, UserId("eva"), CategoryIcon.FOOD)),
            )
            assertSuccess(handler.handle(ChangeCategoryIconCommand(food, ana, CategoryIcon.FOOD)))
            assertPublished(CategoryIconChanged(food, ana, CategoryIcon.FOOD))
        }
}
