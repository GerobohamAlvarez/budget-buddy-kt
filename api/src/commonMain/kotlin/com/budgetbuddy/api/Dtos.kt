package com.budgetbuddy.api

import kotlinx.serialization.Serializable

/** Body of every error response. [message] is for developers, in English; users see the translated [code]. */
@Serializable
data class ErrorDto(
    val code: String,
    val message: String,
)

@Serializable
data class HealthDto(
    val status: String,
)
