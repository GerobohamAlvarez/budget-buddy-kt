// Events of the reporting context: ids, events and the value objects they carry.
// Other contexts may depend on this module to react to these events.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

// Every events module is called "events": its own group keeps Gradle from taking one for another.
group =
    "com.budgetbuddy.reporting"

kotlin {
    jvmToolchain(
        libs.versions.jvm
            .get()
            .toInt(),
    )
}

dependencies {
    api(project(":shared-kernel"))
}
