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
    implementation(project(":platform"))
    // Every bounded context in contexts/ (the same convention as settings.gradle.kts).
    rootProject
        .file("contexts")
        .listFiles()
        ?.filter { File(it, "build.gradle.kts").exists() }
        ?.forEach { implementation(project(":contexts:${it.name}")) }

    testImplementation(testFixtures(project(":shared-kernel")))
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.konsist)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
