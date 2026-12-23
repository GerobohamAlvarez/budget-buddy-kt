package com.budgetbuddy.sharedkernel.infrastructure

/**
 * Another change was saved to the stream since the aggregate was loaded. It is a technical failure:
 * it propagates, and the caller may reload the aggregate and retry the command.
 */
class ConcurrencyConflict(
    val streamId: String,
    val expectedVersion: Long,
    val actualVersion: Long,
) : RuntimeException("Stream $streamId: expected version $expectedVersion, was $actualVersion")
