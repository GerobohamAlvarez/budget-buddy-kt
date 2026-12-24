plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(
        libs.versions.jvm
            .get()
            .toInt(),
    )
}

application {
    mainClass = "com.budgetbuddy.app.ApplicationKt"
}

dependencies {
    implementation(project(":shared-kernel"))
    implementation(project(":platform"))
    implementation(project(":api"))
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.server.body.limit)
    implementation(libs.ktor.server.cors)
    implementation(libs.ktor.server.call.logging)
    implementation(libs.ktor.server.auth)
    implementation(libs.ktor.server.auth.jwt)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.mcp.server)
    implementation(libs.commons.csv)
    implementation(libs.logback.classic)
    // Every bounded context in contexts/ (the same convention as settings.gradle.kts).
    rootProject
        .file("contexts")
        .listFiles()
        ?.filter { File(it, "build.gradle.kts").exists() }
        ?.forEach {
            implementation(project(":contexts:${it.name}"))
            implementation(project(":contexts:${it.name}:events"))
        }

    testImplementation(testFixtures(project(":shared-kernel")))
    testImplementation(testFixtures(project(":platform")))
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.ktor.client.content.negotiation)
    testImplementation(libs.mcp.client)
    testImplementation(libs.konsist)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
