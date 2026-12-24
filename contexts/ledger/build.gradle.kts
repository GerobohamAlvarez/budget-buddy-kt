plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(
        libs.versions.jvm
            .get()
            .toInt(),
    )
}

dependencies {
    implementation(project(":shared-kernel"))
    implementation(project(":contexts:ledger:events"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(project(":contexts:identity:events"))
    implementation(project(":contexts:investments:events"))
    // kordon:dependencies

    testImplementation(testFixtures(project(":shared-kernel")))
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlin.reflect)
    testImplementation(libs.konsist)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
