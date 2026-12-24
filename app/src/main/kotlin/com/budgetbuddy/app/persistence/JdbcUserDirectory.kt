package com.budgetbuddy.app.persistence

import java.sql.ResultSet
import java.time.DayOfWeek
import kotlinx.serialization.json.Json

import com.budgetbuddy.identity.application.port.UserDirectory
import com.budgetbuddy.identity.application.port.UserRecord
import com.budgetbuddy.identity.events.AboutUser
import com.budgetbuddy.identity.events.DateFormat
import com.budgetbuddy.identity.events.Email
import com.budgetbuddy.identity.events.Language
import com.budgetbuddy.identity.events.PasswordHash
import com.budgetbuddy.identity.events.Preferences
import com.budgetbuddy.identity.events.Theme
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.UserId

class JdbcUserDirectory(
    private val database: Database,
) : UserDirectory {
    override suspend fun find(userId: UserId): UserRecord? =
        database.query("$SELECT WHERE user_id = ?", userId.value, read = ::read).firstOrNull()

    override suspend fun findByEmail(email: Email): UserRecord? =
        database.query("$SELECT WHERE email = ?", email.value, read = ::read).firstOrNull()

    override suspend fun save(user: UserRecord) {
        database.execute(
            """
            INSERT INTO users (user_id, email, name, password_hash, language, base_currency, date_format,
                first_day_of_week, theme, about)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (user_id) DO UPDATE SET
                email = excluded.email, name = excluded.name, password_hash = excluded.password_hash,
                language = excluded.language, base_currency = excluded.base_currency,
                date_format = excluded.date_format, first_day_of_week = excluded.first_day_of_week,
                theme = excluded.theme, about = excluded.about
            """,
            user.userId.value,
            user.email.value,
            user.name,
            user.passwordHash?.value,
            user.preferences.language.name,
            user.preferences.baseCurrency.name,
            user.preferences.dateFormat.name,
            user.preferences.firstDayOfWeek.name,
            user.preferences.theme.name,
            Json.encodeToString(user.about),
        )
    }

    override suspend fun clear() {
        database.execute("TRUNCATE users")
    }

    override suspend fun markWithTransactions(userId: UserId) {
        database.execute("INSERT INTO users_with_transactions VALUES (?) ON CONFLICT DO NOTHING", userId.value)
    }

    override suspend fun clearMarks() {
        database.execute("TRUNCATE users_with_transactions")
    }

    private fun read(row: ResultSet) =
        UserRecord(
            UserId(row.getString("user_id")),
            Email(row.getString("email")),
            row.getString("name"),
            Preferences(
                Language.valueOf(row.getString("language")),
                Currency.valueOf(row.getString("base_currency")),
                DateFormat.valueOf(row.getString("date_format")),
                DayOfWeek.valueOf(row.getString("first_day_of_week")),
                Theme.valueOf(row.getString("theme")),
            ),
            row.getString("password_hash")?.let { PasswordHash(it) },
            row.getBoolean("has_transactions"),
            row.getString("about")?.let { Json.decodeFromString<AboutUser>(it) } ?: AboutUser(),
        )

    private companion object {
        const val SELECT =
            "SELECT *, EXISTS (SELECT 1 FROM users_with_transactions t WHERE t.user_id = users.user_id) " +
                "AS has_transactions FROM users"
    }
}
