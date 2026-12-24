import java.util.zip.ZipFile
import javax.inject.Inject

import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.tukaani.xz.XZInputStream

// The app for Windows: a window, the backend and its own Postgres in one installer.
buildscript {
    repositories { mavenCentral() }
    dependencies { classpath("org.tukaani:xz:1.10") }
}

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}

kotlin {
    jvmToolchain(
        libs.versions.jvm
            .get()
            .toInt(),
    )
}

val postgresBinaries by configurations.creating

dependencies {
    postgresBinaries(libs.postgres.windows)
    implementation(project(":shared-kernel"))
    implementation(project(":platform"))
    implementation(project(":app"))
    implementation(project(":frontend"))
    implementation(compose.desktop.currentOs)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.logback.classic)
    testImplementation(project(":api"))
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

/** Leaves only what the server needs, with the libraries of Visual C++ that a new Windows may not have. */
abstract class UnpackPostgres : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val jar: ConfigurableFileCollection

    @get:Internal
    abstract val javaHome: DirectoryProperty

    @get:OutputDirectory
    abstract val target: DirectoryProperty

    @get:Inject
    abstract val archives: ArchiveOperations

    @get:Inject
    abstract val files: FileSystemOperations

    @TaskAction
    fun unpack() {
        val tar = temporaryDir.resolve("postgres.tar")
        ZipFile(jar.singleFile).use { zip ->
            val packed = zip.entries().asSequence().single { it.name.endsWith(".txz") }
            XZInputStream(zip.getInputStream(packed)).use { input -> tar.outputStream().use { input.copyTo(it) } }
        }
        files.sync {
            into(target.dir("windows-x64/postgres"))
            from(archives.tarTree(tar)) { exclude("bin/wx*", "bin/testplug.dll", "include/**", "**/*.lib", "**/*.pdb") }
            from(javaHome.dir("bin")) {
                include("vcruntime140*.dll", "msvcp140*.dll")
                into("bin")
            }
        }
        tar.delete()
    }
}

val jdk = javaToolchains.launcherFor(java.toolchain).map { it.metadata.installationPath }
val unpackPostgres by tasks.registering(UnpackPostgres::class) {
    jar.from(postgresBinaries)
    javaHome.set(jdk)
    target.set(layout.buildDirectory.dir("app-resources"))
}

val desktopVersion = providers.gradleProperty("desktopVersion").get()

compose.desktop.application {
    mainClass = "com.budgetbuddy.desktop.MainKt"
    javaHome = jdk.get().asFile.absolutePath
    jvmArgs("-Xmx512m", "-Dbudgetbuddy.version=$desktopVersion", "-Dfile.encoding=UTF-8")
    nativeDistributions {
        targetFormats(TargetFormat.Msi)
        packageName = "Budget Buddy"
        packageVersion = desktopVersion
        description = "Personal finance on your own computer"
        vendor = "Budget Buddy"
        appResourcesRootDir.set(layout.buildDirectory.dir("app-resources"))
        modules(
            "java.instrument",
            "java.management",
            "java.naming",
            "java.net.http",
            "java.security.jgss",
            "java.sql",
            "jdk.crypto.ec",
            "jdk.unsupported",
        )
        windows {
            iconFile.set(layout.projectDirectory.file("icons/budget-buddy.ico"))
            // Without permissions of administrator, and with the shortcuts of the user.
            perUserInstall = true
            menu = true
            shortcut = true
            // Tells Windows that every version is the same program: never change it.
            upgradeUuid = "6f0b7c1e-2b1d-4e0a-9a57-1f3c8d5b7e42"
        }
    }
}

tasks.matching { it.name == "prepareAppResources" }.configureEach { dependsOn(unpackPostgres) }

tasks.test {
    useJUnitPlatform()
    inputs.files(unpackPostgres)
    systemProperty(
        "compose.application.resources.dir",
        layout.buildDirectory
            .dir("app-resources/windows-x64")
            .get()
            .asFile.path,
    )
}
