package com.budgetbuddy.reporting.application.command

import com.budgetbuddy.sharedkernel.application.Command

/** Every command of the reporting context. Commands outside this hierarchy fail the completeness test. */
sealed interface ReportingCommand<E> : Command<E>
