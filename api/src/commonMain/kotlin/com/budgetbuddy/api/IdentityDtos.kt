package com.budgetbuddy.api

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val name: String,
    val preferences: PreferencesDto = PreferencesDto(),
) {
    override fun toString(): String = "RegisterRequest(hidden)"
}

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
) {
    override fun toString(): String = "LoginRequest(hidden)"
}

@Serializable
data class SessionDto(
    val token: String,
)

/**
 * @property language `es` or `en`.
 * @property baseCurrency ISO code: `EUR`, `USD`, `GBP` or `CHF`.
 * @property dateFormat `dd/MM/yyyy`, `MM/dd/yyyy` or `yyyy-MM-dd`.
 * @property firstDayOfWeek `monday`, `saturday` or `sunday`.
 * @property theme `system`, `light` or `dark`.
 */
@Serializable
data class PreferencesDto(
    val language: String = "es",
    val baseCurrency: String = "EUR",
    val dateFormat: String = "dd/MM/yyyy",
    val firstDayOfWeek: String = "monday",
    val theme: String = "system",
)

@Serializable
data class ProfileDto(
    val email: String,
    val name: String,
    val preferences: PreferencesDto,
    /** The user has transactions, so the base currency cannot change. */
    val baseCurrencyLocked: Boolean,
)

@Serializable
data class UpdateProfileRequest(
    val name: String,
)
