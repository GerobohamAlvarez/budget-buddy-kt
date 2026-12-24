package com.budgetbuddy.investments

import org.junit.jupiter.api.Test

import com.budgetbuddy.sharedkernel.testing.ArchitectureTest

/** Architecture rules of the investments context. When one fails, fix the code, not the test. */
class InvestmentsArchitectureTest :
    ArchitectureTest(
        module = "contexts/investments",
        rootPackage = InvestmentsArchitectureTest::class.java.packageName,
    ) {
    /** The sealed interface every command of the context implements. */
    private val commandInterface = "InvestmentsCommand"

    @Test
    fun `domain does not depend on application or infrastructure`() = assertLayers()

    @Test
    fun `domain uses only the domain layer of the shared kernel`() = assertDomainUsesOnlySharedKernelDomain()

    @Test
    fun `queries and ports expose nothing of the domain`() = assertQueriesExposeNoDomain()

    @Test
    fun `uses no framework`() = assertNoFrameworks()

    @Test
    fun `never uses runCatching`() = assertNoRunCatching()

    @Test
    fun `handlers live in application handler and end in Handler`() = assertHandlersFollowConvention()

    @Test
    fun `every command implements the sealed interface of the context`() = assertCommandsImplement(commandInterface)

    @Test
    fun `other contexts are used only through their events module`() = assertOtherContextsOnlyThroughTheirEvents()

    @Test
    fun `the events module holds only ids, events and value objects`() = assertEventsModuleHoldsOnlyEvents()

    @Test
    fun `the events module does not use the rest of the context`() = assertEventsModuleIsIndependent()
}
