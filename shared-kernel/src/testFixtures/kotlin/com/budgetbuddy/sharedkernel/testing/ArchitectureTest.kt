package com.budgetbuddy.sharedkernel.testing

import kotlin.test.assertTrue

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.provider.KoParentProvider

/**
 * Base class for the architecture test of a module. Each rule reads the production sources of
 * [module] with Konsist and fails listing every violation.
 *
 * ```
 * class ExampleArchitectureTest : ArchitectureTest(module = "contexts/example", rootPackage = "com.example.myapp.example") {
 *     @Test
 *     fun `layers are respected`() = assertLayers()
 * }
 * ```
 *
 * When a rule fails, fix the code, not the test.
 *
 * @param module the Gradle module directory, relative to the project root.
 * @param rootPackage the root package of the module.
 */
abstract class ArchitectureTest(
    private val module: String,
    private val rootPackage: String,
) {
    private val files: List<KoFileDeclaration> by lazy {
        Konsist.scopeFromProduction(moduleName = module).files
    }

    /** `domain` imports nothing from `application` or `infrastructure`; `application` imports nothing from `infrastructure`. */
    protected fun assertLayers() {
        val violations =
            importViolations(layer = "domain") { import ->
                import.startsWith("$rootPackage.application.") || import.startsWith("$rootPackage.infrastructure.")
            } +
                importViolations(layer = "application") { import ->
                    import.startsWith("$rootPackage.infrastructure.")
                }
        assertNoViolations("Layer dependencies are not respected", violations)
    }

    /**
     * From the shared kernel, `domain` only imports its `domain` layer. [sharedKernelPackage] defaults
     * to the `sharedkernel` package next to [rootPackage], as in every generated module.
     */
    protected fun assertDomainUsesOnlySharedKernelDomain(
        sharedKernelPackage: String = rootPackage.substringBeforeLast('.') + ".sharedkernel",
    ) {
        val violations =
            importViolations(layer = "domain") { import ->
                import.startsWith("$sharedKernelPackage.") && !import.startsWith("$sharedKernelPackage.domain.")
            }
        assertNoViolations("domain may only use $sharedKernelPackage.domain from the shared kernel", violations)
    }

    /** Queries, their results and the ports carry no aggregate, entity or policy: who reads does not depend on them. */
    protected fun assertQueriesExposeNoDomain() {
        val violations =
            listOf("application.query", "application.port").flatMap { layer ->
                importViolations(layer) { import -> import.startsWith("$rootPackage.domain.") }
            }
        assertNoViolations("Queries and ports may not use the domain of the context", violations)
    }

    /** From the domain of the contexts it only uses their errors, to translate them, and what is in [allowed]. */
    protected fun assertUsesOnlyErrorsOfDomains(
        vararg allowed: String,
        basePackage: String = rootPackage.substringBeforeLast('.'),
    ) {
        val violations =
            files.flatMap { file ->
                file.imports
                    .map { it.name }
                    .filter { import ->
                        val segments = import.removePrefix("$basePackage.").split('.')
                        import.startsWith("$basePackage.") &&
                            segments.first() != "sharedkernel" &&
                            segments.getOrNull(1) == "domain" &&
                            !isErrorType(import) &&
                            segments.last() !in allowed
                    }.map { import -> "${file.name}: $import" }
            }
        assertNoViolations("$module may only use the errors of the domains", violations)
    }

    /** No import from a framework (Spring, Ktor, JPA…). */
    protected fun assertNoFrameworks() {
        val violations =
            files.flatMap { file ->
                file.imports
                    .filter { import -> frameworkPackages.any { import.name.startsWith(it) } }
                    .map { import -> "${file.name}: ${import.name}" }
            }
        assertNoViolations("Framework packages are not allowed", violations)
    }

    /** Imports only the module's own code, the Kotlin stdlib, kotlinx-coroutines and the JDK. */
    protected fun assertOnlyStdlibAndCoroutines() {
        val allowed = listOf("$rootPackage.", "kotlin.", "kotlinx.coroutines.", "java.")
        val violations =
            files.flatMap { file ->
                file.imports
                    .filter { import -> allowed.none { import.name.startsWith(it) } }
                    .map { import -> "${file.name}: ${import.name}" }
            }
        assertNoViolations("Only the Kotlin stdlib and kotlinx-coroutines are allowed", violations)
    }

    /** `runCatching` is never called: it also catches `CancellationException` and breaks cancellation. */
    protected fun assertNoRunCatching() {
        val call = Regex("""\brunCatching\s*[{(<]""")
        val violations = files.filter { call.containsMatchIn(it.text) }.map { it.name }
        assertNoViolations("runCatching is not allowed", violations)
    }

    /** The classes in [layers] are interfaces, abstract classes or error types. */
    protected fun assertOnlyAbstractionsIn(vararg layers: String) {
        val packages = layers.map { "$rootPackage.$it" }
        val violations =
            files
                .filter { file -> packages.any { isInPackage(file, it) } }
                .flatMap { file -> file.classes() + file.objects() }
                .filterNot { declaration ->
                    declaration is KoClassDeclaration &&
                        (declaration.hasAbstractModifier || parentNames(declaration).any { isErrorType(it) })
                }.map { it.name }
        assertNoViolations(
            "Only interfaces, abstract classes and error types are allowed in ${layers.joinToString()}",
            violations,
        )
    }

    /** Declares no domain type: no aggregate, entity, value object, identity, event or domain exception. */
    protected fun assertNoDomainTypes() {
        val violations =
            files
                .flatMap { file -> file.classesAndInterfacesAndObjects() }
                .filter { declaration -> parentNames(declaration).any { it in domainTypes } }
                .map { it.name }
        assertNoViolations("Domain types are not allowed in $module", violations)
    }

    /** Only bootstrap and wiring: no domain types, handlers or repositories. */
    protected fun assertOnlyWiring() {
        assertNoDomainTypes()
        val violations =
            files
                .flatMap { file -> file.classesAndInterfacesAndObjects() }
                .filter { declaration -> parentNames(declaration).any { it in componentTypes } }
                .map { it.name }
        assertNoViolations("Handlers and repositories belong in a bounded context, not in $module", violations)
    }

    /** Handlers live in `application.handler` and their names end in `Handler`. */
    protected fun assertHandlersFollowConvention() {
        val handlerPackage = "$rootPackage.application.handler"
        val violations =
            files.flatMap { file ->
                val inHandlerPackage = isInPackage(file, handlerPackage)
                file.classesAndObjects().mapNotNull { declaration ->
                    val isHandler = parentNames(declaration).any { it in handlerTypes }
                    when {
                        isHandler && !inHandlerPackage -> {
                            "${declaration.name}: must be in $handlerPackage"
                        }

                        isHandler && !declaration.name.endsWith("Handler") -> {
                            "${declaration.name}: name must end in Handler"
                        }

                        !isHandler && declaration.name.endsWith("Handler") && !inHandlerPackage -> {
                            "${declaration.name}: must be in $handlerPackage"
                        }

                        else -> {
                            null
                        }
                    }
                }
            }
        assertNoViolations("Handlers do not follow the convention", violations)
    }

    /** Every command implements [sealedInterface], the sealed interface of the context's commands. */
    protected fun assertCommandsImplement(sealedInterface: String) {
        val commandPackage = "$rootPackage.application.command"
        val violations =
            files.flatMap { file ->
                val inCommandPackage = isInPackage(file, commandPackage)
                file
                    .classesAndObjects()
                    .filter { declaration ->
                        val parents = parentNames(declaration)
                        val implementsCommandDirectly = "Command" in parents
                        val looksLikeCommand = inCommandPackage && declaration.name.endsWith("Command")
                        implementsCommandDirectly || (looksLikeCommand && sealedInterface !in parents)
                    }.map { "${it.name}: must implement $sealedInterface" }
            }
        assertNoViolations("Commands must implement $sealedInterface", violations)
    }

    /**
     * From another bounded context, only its events module (`<basePackage>.<other>.events`) is imported.
     * [basePackage] defaults to the package that contains [rootPackage], as in every generated context.
     */
    protected fun assertOtherContextsOnlyThroughTheirEvents(
        basePackage: String = rootPackage.substringBeforeLast('.'),
    ) {
        val ownContext = rootPackage.removePrefix("$basePackage.").substringBefore('.')
        val notContexts = setOf(ownContext, "sharedkernel", "platform", "app")
        val violations =
            files.flatMap { file ->
                file.imports
                    .filter { import ->
                        val segments = import.name.removePrefix("$basePackage.").split('.')
                        import.name.startsWith("$basePackage.") &&
                            segments.first() !in notContexts &&
                            segments.getOrNull(1) != "events"
                    }.map { import -> "${file.name}: ${import.name}" }
            }
        assertNoViolations("Another bounded context may only be used through its events module", violations)
    }

    /**
     * The events module of the context ([eventsModule], package [eventsPackage]) holds only ids, sealed
     * interfaces of events, events and the value objects they use. None of them declares functions.
     */
    protected fun assertEventsModuleHoldsOnlyEvents(
        eventsModule: String = "$module/events",
        eventsPackage: String = "$rootPackage.events",
    ) {
        val eventFiles = Konsist.scopeFromProduction(moduleName = eventsModule).files
        val eventInterfaces =
            eventFiles
                .flatMap { it.interfaces() }
                .filter { it.hasSealedModifier && "DomainEvent" in parentNames(it) }
                .map { it.name }
                .toSet()
        val allowedParents = setOf("Identity", "ValueObject", "DomainEvent") + eventInterfaces
        val types =
            eventFiles.flatMap { file ->
                file.classesAndInterfacesAndObjects().mapNotNull { declaration ->
                    if (declaration.name in eventInterfaces || parentNames(declaration).any { it in allowedParents }) {
                        null
                    } else {
                        "${declaration.name}: only ids, events, sealed event interfaces and value objects belong here"
                    }
                }
            }
        val logic =
            eventFiles.flatMap { file ->
                file.functions(includeNested = true).map { "${it.name}: events and their types declare no functions" }
            }
        val outside =
            eventFiles.filterNot { isInPackage(it, eventsPackage) }.map { "${it.name}: must be in $eventsPackage" }
        assertNoViolations("The events module holds only ids, events and value objects", types + logic + outside)
    }

    /** The events module of the context ([eventsModule]) imports nothing from the rest of its context. */
    protected fun assertEventsModuleIsIndependent(
        eventsModule: String = "$module/events",
        eventsPackage: String = "$rootPackage.events",
    ) {
        val violations =
            Konsist.scopeFromProduction(moduleName = eventsModule).files.flatMap { file ->
                file.imports
                    .filter { it.name.startsWith("$rootPackage.") && !it.name.startsWith("$eventsPackage.") }
                    .map { import -> "${file.name}: ${import.name}" }
            }
        assertNoViolations("The events module may not use the rest of its context", violations)
    }

    /** Names of the direct parents, without type arguments: `Command<OrderError>` is `Command`. */
    private fun parentNames(declaration: KoParentProvider): List<String> =
        declaration.parents().map { it.name.substringBefore('<').trim() }

    private fun importViolations(
        layer: String,
        isForbidden: (String) -> Boolean,
    ): List<String> =
        files
            .filter { isInPackage(it, "$rootPackage.$layer") }
            .flatMap { file -> file.imports.filter { isForbidden(it.name) }.map { "${file.name}: ${it.name}" } }

    private fun isInPackage(
        file: KoFileDeclaration,
        packageName: String,
    ): Boolean {
        val filePackage = file.packagee?.name ?: return false
        return filePackage == packageName || filePackage.startsWith("$packageName.")
    }

    private fun isErrorType(parent: String): Boolean =
        parent.endsWith("Exception") || parent.endsWith("Error") || parent == "Throwable"

    private fun assertNoViolations(
        rule: String,
        violations: List<String>,
    ) {
        assertTrue(violations.isEmpty(), "$rule:\n${violations.joinToString("\n") { "  $it" }}")
    }

    private companion object {
        val frameworkPackages =
            listOf(
                "org.springframework.",
                "io.ktor.",
                "io.micronaut.",
                "io.quarkus.",
                "jakarta.",
                "javax.persistence.",
                "javax.inject.",
                "org.hibernate.",
                "org.koin.",
                "dagger.",
                "com.google.inject.",
                "com.fasterxml.jackson.",
                "org.jetbrains.exposed.",
                "io.vertx.",
            )
        val domainTypes = setOf("AggregateRoot", "Entity", "ValueObject", "Identity", "DomainEvent", "DomainException")
        val handlerTypes = setOf("CommandHandler", "QueryHandler", "EventHandler")
        val componentTypes = setOf("CommandHandler", "QueryHandler", "EventHandler", "Repository")
    }
}
