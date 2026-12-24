package com.budgetbuddy.ledger.application.handler

import java.util.UUID

import com.budgetbuddy.identity.events.Language
import com.budgetbuddy.identity.events.UserRegistered
import com.budgetbuddy.ledger.domain.aggregate.Category
import com.budgetbuddy.ledger.domain.repository.CategoryRepository
import com.budgetbuddy.ledger.events.CategoryIcon
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.domain.Outcome

/** Gives a new user some categories to start with, in their language. */
class DefaultCategoriesHandler(
    private val categories: CategoryRepository,
) : EventHandler<UserRegistered> {
    override val eventType = UserRegistered::class

    override suspend fun handle(event: UserRegistered) {
        DefaultCategory.all.forEach { default ->
            val name = if (event.preferences.language == Language.SPANISH) default.spanish else default.english
            val id = CategoryId(UUID.randomUUID().toString())
            val category = Category.create(id, event.userId, name, default.kind, default.color, default.icon)
            check(category is Outcome.Success) { "Invalid default category $name: $category" }
            categories.save(category.value)
        }
    }
}

/** The categories of a new user. */
internal class DefaultCategory(
    val spanish: String,
    val english: String,
    val color: String,
    val icon: CategoryIcon,
    val kind: TransactionKind = TransactionKind.EXPENSE,
) {
    companion object {
        val all =
            listOf(
                DefaultCategory("Vivienda", "Housing", "#1F5AA6", CategoryIcon.HOME),
                DefaultCategory("Comida", "Food", "#BE185D", CategoryIcon.FOOD),
                DefaultCategory("Transporte", "Transport", "#2E9BC9", CategoryIcon.TRANSPORT),
                DefaultCategory("Ocio", "Leisure", "#7C3AED", CategoryIcon.LEISURE),
                DefaultCategory("Salud", "Health", "#0F766E", CategoryIcon.HEALTH),
                DefaultCategory("Ropa", "Clothes", "#8A5A2B", CategoryIcon.CLOTHES),
                DefaultCategory("Suscripciones", "Subscriptions", "#E0A030", CategoryIcon.SCREEN),
                DefaultCategory("Viajes", "Travel", "#B54708", CategoryIcon.TRAVEL),
                DefaultCategory("Formación", "Education", "#B91C1C", CategoryIcon.EDUCATION),
                DefaultCategory("Otros gastos", "Other expenses", "#6B7280", CategoryIcon.OTHER),
                DefaultCategory("Salario", "Salary", "#15803D", CategoryIcon.WORK, TransactionKind.INCOME),
                DefaultCategory("Reembolsos", "Refunds", "#2E9BC9", CategoryIcon.REFUND, TransactionKind.INCOME),
                DefaultCategory("Intereses", "Interest", "#E0A030", CategoryIcon.OTHER, TransactionKind.INCOME),
                DefaultCategory(
                    "Otros ingresos",
                    "Other income",
                    "#6B7280",
                    CategoryIcon.OTHER,
                    TransactionKind.INCOME,
                ),
            )

        /** Icon of a category created before there were icons. */
        fun iconOf(name: String): CategoryIcon =
            all.firstOrNull { name == it.spanish || name == it.english }?.icon ?: CategoryIcon.OTHER
    }
}
