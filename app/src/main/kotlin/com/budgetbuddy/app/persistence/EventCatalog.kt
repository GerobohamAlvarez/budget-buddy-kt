package com.budgetbuddy.app.persistence

import java.math.BigDecimal
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual

import com.budgetbuddy.budgeting.events.BudgetEvent
import com.budgetbuddy.budgeting.events.BudgetId
import com.budgetbuddy.budgeting.events.SavingsGoalEvent
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.identity.events.AccessTokenEvent
import com.budgetbuddy.identity.events.AccessTokenId
import com.budgetbuddy.identity.events.UserEvent
import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.UnitPrice
import com.budgetbuddy.investments.events.Units
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategorizationRuleEvent
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.RecurrenceEvent
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransferEvent
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.platform.eventstore.EventFamily
import com.budgetbuddy.platform.eventstore.EventSerializer
import com.budgetbuddy.platform.eventstore.TextSerializer
import com.budgetbuddy.platform.eventstore.idSerializer

/** The events of every context. A new aggregate adds here its sealed interface and its id. */
fun eventSerializer(): EventSerializer =
    EventSerializer(
        listOf(
            EventFamily(UserEvent::class, UserEvent.serializer()),
            EventFamily(AccessTokenEvent::class, AccessTokenEvent.serializer()),
            EventFamily(AccountEvent::class, AccountEvent.serializer()),
            EventFamily(CategoryEvent::class, CategoryEvent.serializer()),
            EventFamily(TransactionEvent::class, TransactionEvent.serializer()),
            EventFamily(TransferEvent::class, TransferEvent.serializer()),
            EventFamily(RecurrenceEvent::class, RecurrenceEvent.serializer()),
            EventFamily(CategorizationRuleEvent::class, CategorizationRuleEvent.serializer()),
            EventFamily(BudgetEvent::class, BudgetEvent.serializer()),
            EventFamily(SavingsGoalEvent::class, SavingsGoalEvent.serializer()),
            EventFamily(FundEvent::class, FundEvent.serializer()),
        ),
        SerializersModule {
            contextual(idSerializer(::AccessTokenId))
            contextual(idSerializer(::AccountId))
            contextual(idSerializer(::CategoryId))
            contextual(idSerializer(::TransactionId))
            contextual(idSerializer(::TransferId))
            contextual(idSerializer(::RecurrenceId))
            contextual(idSerializer(::CategorizationRuleId))
            contextual(idSerializer(::BudgetId))
            contextual(idSerializer(::SavingsGoalId))
            contextual(idSerializer(::FundId))
            contextual(idSerializer(::OrderId))
            contextual(TextSerializer("Units", { it.value.toPlainString() }, { Units(BigDecimal(it)) }))
            contextual(TextSerializer("UnitPrice", { it.value.toPlainString() }, { UnitPrice(BigDecimal(it)) }))
        },
    )
