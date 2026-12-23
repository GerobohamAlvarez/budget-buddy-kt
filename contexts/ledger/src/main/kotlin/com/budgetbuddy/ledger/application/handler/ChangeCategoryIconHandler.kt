package com.budgetbuddy.ledger.application.handler

import com.budgetbuddy.ledger.application.command.ChangeCategoryIconCommand
import com.budgetbuddy.ledger.domain.aggregate.CategoryError
import com.budgetbuddy.ledger.domain.repository.CategoryRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome

class ChangeCategoryIconHandler(
    private val categoryRepository: CategoryRepository,
) : CommandHandler<ChangeCategoryIconCommand, CategoryError> {
    override val commandType = ChangeCategoryIconCommand::class

    override suspend fun handle(command: ChangeCategoryIconCommand): Outcome<CategoryError, Unit> {
        val category =
            categoryRepository.loadOwned(command.categoryId, command.userId)
                ?: return Outcome.Failure(CategoryError.NotFound)
        category.changeIcon(command.icon)
        categoryRepository.save(category)
        return Outcome.Success(Unit)
    }
}
