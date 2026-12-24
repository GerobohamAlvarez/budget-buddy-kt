pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

plugins {
    // Downloads the JDK of the toolchain if it is not installed.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "budget-buddy-kt"

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        google()
    }
}

include(":app", ":shared-kernel", ":platform", ":api", ":frontend", ":desktop")

// Every directory in contexts/ with a build.gradle.kts is a bounded context module, and its
// events/ directory, when it has one, the module with the events of that context.
file("contexts")
    .listFiles()
    ?.filter { File(it, "build.gradle.kts").exists() }
    ?.forEach { context ->
        include(":contexts:${context.name}")
        if (File(context, "events/build.gradle.kts").exists()) {
            include(":contexts:${context.name}:events")
        }
    }
