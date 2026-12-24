package com.budgetbuddy.investments.application.command

import com.budgetbuddy.sharedkernel.application.Command

/** Every command of the investments context. Commands outside this hierarchy fail the completeness test. */
sealed interface InvestmentsCommand<E> : Command<E>
