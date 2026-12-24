/**
 * The package and preview rules from AGENTS.md, as code. `checkPackageStructure` runs them on every source file:
 * classes are grouped by screen (presentation) or concept (domain, data), and previews stay with their composable.
 */
object PackageRules {
    private const val BASE_PACKAGE = "com.almudier.mygarage"

    private val LAYERS = setOf("presentation", "domain", "data")

    private val FEATURE_PACKAGES = LAYERS + "navigation"

    private val TYPE_FOLDERS = setOf(
        "model", "models", "repository", "repositories", "mapper", "mappers", "remote", "usecase", "usecases",
        "viewmodel", "viewmodels", "screens", "dto", "dtos", "dao", "daos",
    )

    private val PREVIEW_FILE = Regex(".*(Previews|ScreenPreview)\\.kt")

    private val SOURCE_ROOT = Regex("(?:^|.*?/)src/[^/]+/(?:java|kotlin)/(.+)")

    /** What is wrong with [path] (relative to the root project, with `/`), or null when it follows the rules. */
    fun violation(path: String): String? {
        val inSourceRoot = SOURCE_ROOT.matchEntire(path)?.groupValues?.get(1) ?: return null
        val fileName = inSourceRoot.substringAfterLast('/')
        if (PREVIEW_FILE.matches(fileName)) {
            return "$path: move these previews to the bottom of the file that declares the composable"
        }

        val packages = inSourceRoot.removePrefix(BASE_PACKAGE.replace('.', '/') + "/").split('/').dropLast(1)
        // The first package is the module's own name (a feature may be called "data"); :app has none.
        val firstLayer = if (path.startsWith("app/")) 0 else 1
        val isFeature = !path.startsWith("app/") && !path.startsWith("core/") && !path.contains("/api/src/")
        if (isFeature && packages.getOrNull(1) !in FEATURE_PACKAGES) {
            return "$path: move it into navigation/, presentation/<screen>/, domain/<concept>/ or data/<concept>/"
        }
        val layer = (firstLayer until packages.size).firstOrNull { packages[it] in LAYERS } ?: return null
        val inLayer = packages.drop(layer + 1)
        val group = if (packages[layer] == "presentation") "screen" else "concept"
        val typeFolder = inLayer.firstOrNull { it in TYPE_FOLDERS }
        return when {
            inLayer.isEmpty() -> "$path: move it into a $group package, ${packages[layer]}/<$group>/"
            typeFolder != null -> "$path: group by $group instead of by type ($typeFolder/)"
            else -> null
        }
    }
}
