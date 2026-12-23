package com.budgetbuddy.app.persistence

import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.contextual

import com.budgetbuddy.identity.events.UserEvent
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.platform.eventstore.EventFamily
import com.budgetbuddy.platform.eventstore.EventSerializer
import com.budgetbuddy.platform.eventstore.idSerializer

/** The events of every context. A new aggregate adds here its sealed interface and its id. */
fun eventSerializer(): EventSerializer =
    EventSerializer(
        listOf(
            EventFamily(UserEvent::class, UserEvent.serializer()),
            EventFamily(AccountEvent::class, AccountEvent.serializer()),
            EventFamily(CategoryEvent::class, CategoryEvent.serializer()),
            EventFamily(TransactionEvent::class, TransactionEvent.serializer()),
        ),
        SerializersModule {
            contextual(idSerializer(::AccountId))
            contextual(idSerializer(::CategoryId))
            contextual(idSerializer(::TransactionId))
        },
    )
