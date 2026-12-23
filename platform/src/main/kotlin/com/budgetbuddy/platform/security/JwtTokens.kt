package com.budgetbuddy.platform.security

import java.time.Clock
import java.time.Duration

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm

import com.budgetbuddy.sharedkernel.domain.UserId

/** Issues and verifies the session tokens (HS256), whose subject is the user id. */
class JwtTokens(
    secret: String,
    private val clock: Clock,
    val validity: Duration = Duration.ofHours(1),
) {
    init {
        require(secret.length >= MIN_SECRET_LENGTH) { "The JWT secret needs at least $MIN_SECRET_LENGTH characters" }
    }

    private val algorithm = Algorithm.HMAC256(secret)

    val verifier: JWTVerifier =
        (JWT.require(algorithm).withIssuer(ISSUER).withAudience(AUDIENCE) as JWTVerifier.BaseVerification).build(clock)

    /** [credentials] changes with the password, so a new password makes the older tokens invalid. */
    fun issue(
        userId: UserId,
        credentials: String,
    ): String {
        val now = clock.instant()
        return JWT
            .create()
            .withIssuer(ISSUER)
            .withAudience(AUDIENCE)
            .withSubject(userId.value)
            .withClaim(CREDENTIALS_CLAIM, credentials)
            .withIssuedAt(now)
            .withExpiresAt(now.plus(validity))
            .sign(algorithm)
    }

    companion object {
        const val ISSUER = "budget-buddy"
        const val AUDIENCE = "budget-buddy-web"
        const val CREDENTIALS_CLAIM = "cred"
        const val MIN_SECRET_LENGTH = 32
    }
}
