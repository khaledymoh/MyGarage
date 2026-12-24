import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency

/**
 * `app.module.graph` (root project only): registers `checkModuleGraph`, which fails the build when a module depends
 * on something the architecture forbids. It also runs `checkPackageStructure`, which fails on misplaced classes and
 * separate preview files. `checkCodeStyle` checks names and order, `checkDocSizes` keeps the agent files short. The
 * rules are in [ModuleRules], [PackageRules], [CodeStyleRules] and [DocRules].
 */
class ModuleGraphConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        check(target == target.rootProject) { "app.module.graph must be applied to the root project" }
        val violations = target.provider {
            target.subprojects
                .flatMap { module ->
                    module.configurations.flatMap { configuration ->
                        configuration.dependencies.withType(ProjectDependency::class.java)
                            .mapNotNull { ModuleRules.violation(module.path, configuration.name, it.path) }
                    }
                }
                .distinct()
        }
        val rootDir = target.rootDir
        val sources = target.files(
            target.subprojects.map { module ->
                module.fileTree(module.projectDir) { include("src/**/*.kt", "src/**/*.java") }
            },
        )
        val packageStructure = target.tasks.register("checkPackageStructure") {
            group = "verification"
            description = "Fails when a class isn't in a screen or concept package, or previews have their own file."
            inputs.files(sources)
            doLast {
                val found = sources.files
                    .map { it.relativeTo(rootDir).invariantSeparatorsPath }
                    .sorted()
                    .mapNotNull(PackageRules::violation)
                if (found.isNotEmpty()) {
                    throw GradleException(
                        "Package structure violations (see Packages in AGENTS.md):\n" + found.joinToString("\n") { "  - $it" },
                    )
                }
                logger.lifecycle("Package structure OK")
            }
        }
        target.tasks.register("checkModuleGraph") {
            group = "verification"
            dependsOn(packageStructure)
            description = "Fails when a module depends on a module the architecture rules forbid."
            inputs.property("violations", violations)
            doLast {
                val found = violations.get()
                if (found.isNotEmpty()) {
                    throw GradleException("Module graph violations:\n" + found.joinToString("\n") { "  - $it" })
                }
                logger.lifecycle("Module graph OK")
            }
        }
        val kotlinSources = sources.filter { it.extension == "kt" }
        target.tasks.register("checkCodeStyle") {
            group = "verification"
            description = "Fails on enum values that aren't ALL_CAPS and on an init block above a property."
            inputs.files(kotlinSources)
            doLast {
                val found = kotlinSources.files.sorted()
                    .flatMap { CodeStyleRules.violations(it.relativeTo(rootDir).invariantSeparatorsPath, it.readText()) }
                if (found.isNotEmpty()) {
                    throw GradleException(
                        "Code style violations (see the code-style skill):\n" + found.joinToString("\n") { "  - $it" },
                    )
                }
                logger.lifecycle("Code style OK")
            }
        }
        val docs = target.files("AGENTS.md", "bugs.md", "progress.md") +
            target.fileTree("docs/modules") { include("*.md") }
        target.tasks.register("checkDocSizes") {
            group = "verification"
            description = "Warns at 90% of the size limit of an agent file and fails above it."
            inputs.files(docs)
            doLast {
                val problems = docs.files
                    .filter { it.isFile }
                    .sorted()
                    .flatMap { DocRules.check(it.relativeTo(rootDir).invariantSeparatorsPath, it.readText()) }
                val (failures, warnings) = problems.partition { it.isFailure }
                warnings.forEach { logger.warn("Almost full: ${it.message}") }
                if (failures.isNotEmpty()) {
                    throw GradleException(
                        "Over the limit (see Files That Stay Short in AGENTS.md):\n" +
                            failures.joinToString("\n") { "  - ${it.message}" },
                    )
                }
                logger.lifecycle("Doc sizes OK")
            }
        }
    }
}

/** The dependency rules from the architecture-overview skill, as code. */
object ModuleRules {
    private const val TESTING = ":core:testing"

    private val CHECKED_CONFIGURATIONS = setOf(
        "api", "implementation", "compileOnly", "runtimeOnly", "debugImplementation", "releaseImplementation",
    )

    private val PURE_KOTLIN = setOf(":core:domain", ":core:common")

    private fun kind(path: String): Kind = when {
        path == ":app" -> Kind.APP
        path == ":core" || path.startsWith(":core:") -> Kind.CORE
        path == ":resources" -> Kind.RESOURCES
        path.endsWith(":api") -> Kind.API
        else -> Kind.FEATURE
    }

    /** What is wrong with [from] depending on [to] through [configuration], or null when it follows the rules. */
    fun violation(from: String, configuration: String, to: String): String? = when {
        to == TESTING ->
            "$from depends on $TESTING with $configuration; only testImplementation may use it"
                .takeIf { from != TESTING && configuration != "testImplementation" }
        configuration in CHECKED_CONFIGURATIONS -> violation(from, to)
        else -> null
    }

    private fun violation(from: String, to: String): String? {
        val fromKind = kind(from)
        val toKind = kind(to)
        return when {
            // Holds only strings, and the convention plugins add it to every module.
            toKind == Kind.RESOURCES -> null
            from == ":core:common" ->
                "$from is the bottom layer and must not depend on $to"
            from in PURE_KOTLIN && to != ":core:common" ->
                "$from is pure Kotlin and may depend only on :core:common, not $to"
            from == ":core:presentation" && to == ":core:data" ->
                ":core:presentation must not depend on :core:data (go through :core:domain)"
            fromKind == Kind.CORE && (toKind == Kind.FEATURE || toKind == Kind.API) ->
                "core module $from must not depend on feature module $to"
            fromKind == Kind.API && toKind != Kind.API && to !in PURE_KOTLIN ->
                "$from is an :api module and may depend only on :core:domain, :core:common or other :api modules, not $to"
            toKind == Kind.FEATURE && fromKind != Kind.APP ->
                "$from depends on the feature implementation $to; depend on $to:api instead"
            else -> null
        }
    }

    private enum class Kind { APP, CORE, RESOURCES, API, FEATURE }
}
