package com.budgetbuddy.budgeting.application.command

import com.budgetbuddy.sharedkernel.application.Command

/** Every command of the budgeting context. Commands outside this hierarchy fail the completeness test. */
sealed interface BudgetingCommand<E> : Command<E>
