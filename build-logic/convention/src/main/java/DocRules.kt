import java.util.Locale

/**
 * The limits from "Files That Stay Short" in AGENTS.md, as code. `checkDocSizes` runs them. The agent files are not in
 * Git, so a missing file is skipped: the check passes in a fresh clone and on GitHub.
 */
object DocRules {
    private const val WARN_AT = 0.9
    private const val MAX_FINISHED = 10
    private const val MAX_LINE_CHARS = 200
    private const val FINISHED = "✅"

    private val MARKS = listOf(FINISHED, "🔄", "📝", "⛔")

    /** Problems of the file at [path] (relative to the root project, with `/`). */
    fun check(path: String, text: String): List<Problem> = when {
        path == "AGENTS.md" -> size(
            path, text, 22,
            "Move component details to docs/design-system.md, motion to docs/motion.md, the leader's rules to " +
                "docs/development-leader.md, module details to docs/modules/<module>.md and how-to to the matching skill.",
        )
        path == "bugs.md" -> size(
            path, text, 10,
            "Take fixed bugs out; move the details of a bug to the change that fixes it.",
        )
        path == "progress.md" -> progress(path, text)
        path.startsWith("docs/modules/") -> size(
            path, text, 8,
            "Move behaviour to openspec/specs/, how-to to the matching skill, or one topic to docs/modules/<module>-<topic>.md.",
        )
        else -> emptyList()
    }

    private fun size(path: String, text: String, limitKb: Int, moveTo: String): List<Problem> {
        // CRLF counts as one byte, so the result doesn't depend on the line endings of the machine.
        val bytes = text.replace("\r\n", "\n").toByteArray().size
        val limit = limitKb * 1024
        if (bytes < limit * WARN_AT) return emptyList()

        val kb = String.format(Locale.ROOT, "%.1f", bytes / 1024.0)
        return listOf(Problem("$path is $kb KB ($bytes bytes), the limit is $limitKb KB. $moveTo", bytes > limit))
    }

    /** One line per change with a limited length, and only the last finished ones. Text above the first change is free. */
    private fun progress(path: String, text: String): List<Problem> {
        val lines = text.lines().map { it.trim() }
        fun mark(line: String) = line.removePrefix("- ").removePrefix("* ").let { entry -> MARKS.firstOrNull(entry::startsWith) }
        val firstEntry = lines.indexOfFirst { mark(it) != null }
        if (firstEntry < 0) return emptyList()

        val details = "Keep one short line and move the details to the change folder."
        val problems = mutableListOf<Problem>()
        lines.forEachIndexed { index, line ->
            if (index < firstEntry || line.isEmpty() || line.startsWith("#")) return@forEachIndexed

            val chars = line.codePointCount(0, line.length)
            val where = "$path line ${index + 1}"
            if (mark(line) == null) {
                problems += Problem("$where is not a change line (- <mark> <change-id>: <summary>). $details", true)
            } else if (chars >= MAX_LINE_CHARS * WARN_AT) {
                problems += Problem("$where has $chars characters, the limit is $MAX_LINE_CHARS. $details", chars > MAX_LINE_CHARS)
            }
        }
        // No warning before the limit: a full list of the last finished changes is its normal state.
        val finished = lines.count { mark(it) == FINISHED }
        if (finished > MAX_FINISHED) {
            problems += Problem(
                "$path lists $finished finished changes, the limit is $MAX_FINISHED. Take the oldest out; they stay in openspec/changes/archive/.",
                true,
            )
        }
        return problems
    }

    class Problem(val message: String, val isFailure: Boolean)
}
