package com.budgetbuddy.platform

import org.junit.jupiter.api.Test

import com.budgetbuddy.sharedkernel.testing.ArchitectureTest

/** Architecture rules of the platform module. When one fails, fix the code, not the test. */
class PlatformArchitectureTest :
    ArchitectureTest(
        module = "platform",
        rootPackage = PlatformArchitectureTest::class.java.packageName,
    ) {
    @Test
    fun `contains no domain types`() = assertNoDomainTypes()
}
