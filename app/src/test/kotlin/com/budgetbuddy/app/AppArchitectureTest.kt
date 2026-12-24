package com.budgetbuddy.app

import org.junit.jupiter.api.Test

import com.budgetbuddy.sharedkernel.testing.ArchitectureTest

/** Architecture rules of the app module. When one fails, fix the code, not the test. */
class AppArchitectureTest :
    ArchitectureTest(
        module = "app",
        rootPackage = AppArchitectureTest::class.java.packageName,
    ) {
    @Test
    fun `holds only bootstrap and wiring`() = assertOnlyWiring()

    /** `Isin` only tells which column of a file has the ISIN. */
    @Test
    fun `takes from the domains only their errors`() = assertUsesOnlyErrorsOfDomains("Isin")
}
