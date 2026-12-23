package com.budgetbuddy.sharedkernel

import org.junit.jupiter.api.Test

import com.budgetbuddy.sharedkernel.testing.ArchitectureTest

/** Architecture rules of the shared kernel. When one fails, fix the code, not the test. */
class SharedKernelArchitectureTest :
    ArchitectureTest(
        module = "shared-kernel",
        rootPackage = SharedKernelArchitectureTest::class.java.packageName,
    ) {
    @Test
    fun `domain does not depend on application or infrastructure`() = assertLayers()

    @Test
    fun `depends only on the Kotlin stdlib and kotlinx-coroutines`() = assertOnlyStdlibAndCoroutines()

    @Test
    fun `uses no framework`() = assertNoFrameworks()

    @Test
    fun `never uses runCatching`() = assertNoRunCatching()

    @Test
    fun `application and infrastructure hold only abstractions and error types`() =
        assertOnlyAbstractionsIn("application", "infrastructure")
}
