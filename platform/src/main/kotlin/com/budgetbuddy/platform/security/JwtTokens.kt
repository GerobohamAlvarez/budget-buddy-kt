package com.budgetbuddy.platform.security

import java.time.Clock
import java.time.Duration
import java.time.Instant

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.interfaces.Payload

import com.budgetbuddy.sharedkernel.domain.UserId

/** Issues and verifies the session tokens (HS256), whose subject is the user id. */
class JwtTokens(
    secret: String,
    private val clock: Clock,
    val validity: Duration = Duration.ofHours(1),
    private val longest: Duration = Duration.ofDays(30),
) {
    init {
        require(secret.length >= MIN_SECRET_LENGTH) { "The JWT secret needs at least $MIN_SECRET_LENGTH characters" }
    }

    private val algorithm = Algorithm.HMAC256(secret)

    val verifier: JWTVerifier =
        (JWT.require(algorithm).withIssuer(ISSUER).withAudience(AUDIENCE) as JWTVerifier.BaseVerification).build(clock)

    /**
     * [credentials] changes with the password, so a new password makes the older tokens invalid.
     * [signedInAt] is when the user gave it, kept from one token to the next.
     */
    fun issue(
        userId: UserId,
        credentials: String,
        signedInAt: Instant = clock.instant(),
    ): String {
        val now = clock.instant()
        return JWT
            .create()
            .withIssuer(ISSUER)
            .withAudience(AUDIENCE)
            .withSubject(userId.value)
            .withClaim(CREDENTIALS_CLAIM, credentials)
            .withClaim(SIGNED_IN_CLAIM, signedInAt)
            .withIssuedAt(now)
            .withExpiresAt(now.plus(validity))
            .sign(algorithm)
    }

    /** Replaces a valid [token]; null if its user has to sign in again because the last time is long ago. */
    fun renew(token: Payload): String? {
        val signedInAt = token.getClaim(SIGNED_IN_CLAIM).asInstant() ?: token.issuedAtAsInstant
        if (clock.instant() >= signedInAt.plus(longest)) return null
        return issue(UserId(token.subject), token.getClaim(CREDENTIALS_CLAIM).asString(), signedInAt)
    }

    companion object {
        const val ISSUER = "budget-buddy"
        const val AUDIENCE = "budget-buddy-web"
        const val CREDENTIALS_CLAIM = "cred"
        private const val SIGNED_IN_CLAIM = "since"
        const val MIN_SECRET_LENGTH = 32
    }
}
