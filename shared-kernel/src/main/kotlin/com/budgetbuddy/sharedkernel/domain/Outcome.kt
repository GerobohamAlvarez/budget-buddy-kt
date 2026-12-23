package com.budgetbuddy.sharedkernel.domain

/**
 * Result of an operation that can fail with an expected business error.
 *
 * - [Success] carries the value.
 * - [Failure] carries the error, usually a case of the aggregate's `sealed interface` of errors.
 *
 * Technical failures (database down, `ConcurrencyConflict`) are thrown, never wrapped here.
 *
 * ```
 * when (val outcome = order.place(items)) {
 *     is Outcome.Success -> ...
 *     is Outcome.Failure -> ...
 * }
 * ```
 */
sealed interface Outcome<out E, out T> {
    data class Success<T>(
        val value: T,
    ) : Outcome<Nothing, T>

    data class Failure<E>(
        val error: E,
    ) : Outcome<E, Nothing>
}

/** Transforms the value of a [Outcome.Success]; a failure stays as it is. */
inline fun <E, T, R> Outcome<E, T>.map(transform: (T) -> R): Outcome<E, R> =
    when (this) {
        is Outcome.Success -> Outcome.Success(transform(value))
        is Outcome.Failure -> this
    }

/** Chains another operation that can fail; a failure stays as it is. */
inline fun <E, T, R> Outcome<E, T>.flatMap(transform: (T) -> Outcome<E, R>): Outcome<E, R> =
    when (this) {
        is Outcome.Success -> transform(value)
        is Outcome.Failure -> this
    }

/** Turns both cases into a single value. */
inline fun <E, T, R> Outcome<E, T>.fold(
    onFailure: (E) -> R,
    onSuccess: (T) -> R,
): R =
    when (this) {
        is Outcome.Success -> onSuccess(value)
        is Outcome.Failure -> onFailure(error)
    }

/** The value of a success, or the result of [onFailure] for the error. */
inline fun <E, T> Outcome<E, T>.getOrElse(onFailure: (E) -> T): T =
    when (this) {
        is Outcome.Success -> value
        is Outcome.Failure -> onFailure(error)
    }
