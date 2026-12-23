package com.budgetbuddy.ledger.application.command

import com.budgetbuddy.ledger.domain.aggregate.CategoryError
import com.budgetbuddy.ledger.events.CategoryIcon
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.domain.UserId

data class ChangeCategoryIconCommand(
    val categoryId: CategoryId,
    val userId: UserId,
    val icon: CategoryIcon,
) : LedgerCommand<CategoryError>
