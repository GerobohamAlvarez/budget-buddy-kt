// Events of the investments context: ids, events and the value objects they carry.
// Other contexts may depend on this module to react to these events.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

// Every events module is called "events": its own group keeps Gradle from taking one for another.
group =
    "com.budgetbuddy.investments"

kotlin {
    jvmToolchain(
        libs.versions.jvm
            .get()
            .toInt(),
    )
}

dependencies {
    api(project(":shared-kernel"))
    api(project(":contexts:ledger:events"))
    // The only framework allowed here: events are stored as JSON.
    implementation(libs.kotlinx.serialization.json)
}

// The jar needs its own name too: they all end up in the same directory of the application.
base {
    archivesName = "investments-events"
}
