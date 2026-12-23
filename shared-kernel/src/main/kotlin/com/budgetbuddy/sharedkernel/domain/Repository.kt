package com.budgetbuddy.sharedkernel.domain

/**
 * Loads and saves aggregates of type [A]. Each aggregate declares its own repository interface
 * in `domain` and its implementation lives in `infrastructure`.
 */
interface Repository<A : AggregateRoot<ID, *>, ID : Identity> {
    /** The aggregate with [id], rebuilt from its history, or null if it does not exist. */
    suspend fun load(id: ID): A?

    /**
     * Persists the new events of [aggregate]. Throws `ConcurrencyConflict` if another change
     * was saved since the aggregate was loaded.
     */
    suspend fun save(aggregate: A)
}
