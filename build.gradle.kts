import com.diffplug.gradle.spotless.SpotlessExtension
import com.diffplug.spotless.LineEnding

plugins {
    // `base` gives the root project a `check` task, so `./gradlew build` also checks the root files.
    base
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose) apply false
    alias(libs.plugins.spotless)
}

val ktlintVersion = libs.versions.ktlint.get()
val editorConfig = file(".editorconfig")

// Formatting for every module: ktlint for Kotlin, with the rules in .editorconfig, and whitespace
// for the other text files. `spotlessCheck` runs with `check`, so `./gradlew build` fails on
// unformatted files; `./gradlew spotlessApply` formats them.
allprojects {
    apply(plugin = "com.diffplug.spotless")
    configure<SpotlessExtension> {
        // LF everywhere, as .editorconfig and .gitattributes say, also before the first commit on Windows.
        lineEndings = LineEnding.UNIX
        kotlin {
            target("src/**/*.kt")
            ktlint(ktlintVersion)
                .setEditorConfigPath(editorConfig)
                // Composables are named like types, as Compose recommends.
                .editorConfigOverride(mapOf("ktlint_function_naming_ignore_when_annotated_with" to "Composable"))
        }
        kotlinGradle {
            target("*.gradle.kts")
            ktlint(ktlintVersion).setEditorConfigPath(editorConfig)
        }
        format("misc") {
            target("*.md", "*.yaml", "*.toml", "*.properties", ".gitignore", ".editorconfig")
            trimTrailingWhitespace()
            endWithNewline()
        }
    }
}
