package com.budgetbuddy.ledger.application.handler

import java.util.UUID

import com.budgetbuddy.identity.events.Language
import com.budgetbuddy.identity.events.UserRegistered
import com.budgetbuddy.ledger.domain.aggregate.Category
import com.budgetbuddy.ledger.domain.repository.CategoryRepository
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
        defaults.forEach { default ->
            val name = if (event.preferences.language == Language.SPANISH) default.spanish else default.english
            val id = CategoryId(UUID.randomUUID().toString())
            val category = Category.create(id, event.userId, name, default.kind, default.color)
            check(category is Outcome.Success) { "Invalid default category $name: $category" }
            categories.save(category.value)
        }
    }

    private class Default(
        val spanish: String,
        val english: String,
        val color: String,
        val kind: TransactionKind = TransactionKind.EXPENSE,
    )

    private companion object {
        val defaults =
            listOf(
                Default("Vivienda", "Housing", "#1F5AA6"),
                Default("Comida", "Food", "#B54708"),
                Default("Transporte", "Transport", "#2E9BC9"),
                Default("Ocio", "Leisure", "#7C3AED"),
                Default("Salud", "Health", "#0F766E"),
                Default("Ropa", "Clothes", "#BE185D"),
                Default("Otros gastos", "Other expenses", "#6B7280"),
                Default("Salario", "Salary", "#15803D", TransactionKind.INCOME),
                Default("Reembolsos", "Refunds", "#E0A030", TransactionKind.INCOME),
                Default("Otros ingresos", "Other income", "#6B7280", TransactionKind.INCOME),
            )
    }
}
