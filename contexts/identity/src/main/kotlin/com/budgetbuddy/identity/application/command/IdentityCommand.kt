package com.budgetbuddy.identity.application.command

import com.budgetbuddy.sharedkernel.application.Command

/** Every command of the identity context. Commands outside this hierarchy fail the completeness test. */
sealed interface IdentityCommand<E> : Command<E>
