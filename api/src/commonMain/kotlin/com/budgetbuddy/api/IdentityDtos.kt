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

@Serializable
data class PasswordRequest(
    val currentPassword: String,
    val newPassword: String,
) {
    override fun toString(): String = "PasswordRequest(hidden)"
}

/** [scope]: `advice`, `read`, `propose` or `read_write`. */
@Serializable
data class NewTokenRequest(
    val name: String,
    val scope: String,
)

/** The only time [token] is shown: the server only keeps its hash. */
@Serializable
data class IssuedTokenDto(
    val id: String,
    val token: String,
) {
    override fun toString(): String = "IssuedTokenDto(id=$id)"
}

/** [expiresOn] is the first day it does not work. */
@Serializable
data class AccessTokenDto(
    val id: String,
    val name: String,
    val scope: String,
    val issuedOn: String,
    val expiresOn: String,
)

/** A call of an assistant. [calledAt] is an ISO-8601 instant; [errorCode] is null if it worked. */
@Serializable
data class McpCallDto(
    val tokenName: String,
    val tool: String,
    val calledAt: String,
    val errorCode: String?,
)
