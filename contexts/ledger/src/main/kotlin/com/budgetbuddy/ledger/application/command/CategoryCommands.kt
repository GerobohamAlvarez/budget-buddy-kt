package com.budgetbuddy.ledger.application.command

import com.budgetbuddy.ledger.domain.aggregate.CategoryError
import com.budgetbuddy.ledger.events.CategoryIcon
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.UserId

data class CreateCategoryCommand(
    val categoryId: CategoryId,
    val userId: UserId,
    val name: String,
    val kind: TransactionKind,
    val color: String,
    val icon: CategoryIcon = CategoryIcon.OTHER,
) : LedgerCommand<CategoryError>

data class RenameCategoryCommand(
    val categoryId: CategoryId,
    val userId: UserId,
    val name: String,
) : LedgerCommand<CategoryError>

data class ChangeCategoryColorCommand(
    val categoryId: CategoryId,
    val userId: UserId,
    val color: String,
) : LedgerCommand<CategoryError>

/** Moves everything the category has to [replacementId], needed only if it has something. */
data class DeleteCategoryCommand(
    val categoryId: CategoryId,
    val userId: UserId,
    val replacementId: CategoryId?,
) : LedgerCommand<CategoryError>
