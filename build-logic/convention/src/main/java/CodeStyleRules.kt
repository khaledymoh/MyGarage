/** The part of the code-style skill a build can check. `checkCodeStyle` runs it on every Kotlin source file. */
object CodeStyleRules {
    private val ALL_CAPS = Regex("[A-Z][A-Z0-9_]*")
    private val ENUM_HEADER = Regex("\\benum\\s+class\\s+\\w+")
    private val TYPE_KEYWORD = Regex("\\b(class|object|interface)\\b")
    private val DECLARATION = Regex("\\b(class|object|interface|fun|val|var|typealias)\\b")
    private val ANNOTATION = Regex("@[\\w.:]+(\\s*\\([^()]*(\\([^()]*\\)[^()]*)*\\))?")
    private val INIT_BLOCK = Regex("init\\s*\\{.*")
    private val PROPERTY = Regex("((public|private|protected|internal|override|open|final|abstract|lateinit|const)\\s+)*(val|var)\\s.*")

    /** What is wrong in the file at [path], one message per problem. */
    fun violations(path: String, source: String): List<String> {
        val code = withoutTextAndComments(source)
        return (enumValues(code) + initBeforeProperty(code)).sortedBy { it.first }.map { (offset, message) ->
            val line = code.take(offset).count { it == '\n' } + 1
            "$path:$line: $message"
        }
    }

    private fun enumValues(code: String): List<Pair<Int, String>> = ENUM_HEADER.findAll(code).flatMap { header ->
        val open = bodyStart(code, header.range.last + 1) ?: return@flatMap emptyList()
        entries(code, open + 1).mapNotNull { (start, text) ->
            val name = Regex("\\w+").find(ANNOTATION.replace(text, "").trim())?.value ?: return@mapNotNull null
            if (ALL_CAPS.matches(name)) return@mapNotNull null

            val expected = name.replace(Regex("([a-z0-9])([A-Z])"), "$1_$2").uppercase()
            val offset = start + text.indexOf(name)
            offset to "enum value $name must be $expected (if it is saved or sent, give it a storedValue with the old name)"
        }
    }.toList()

    /** The offset of the brace that opens the body of the type whose header continues at [from], or null without a body. */
    private fun bodyStart(code: String, from: Int): Int? {
        var parens = 0
        for (i in from until code.length) {
            when (code[i]) {
                '(' -> parens++
                ')' -> parens--
                '{' -> if (parens == 0) return i
                '}' -> if (parens == 0) return null
            }
            if (parens == 0 && DECLARATION.matchesAt(code, i)) return null
        }
        return null
    }

    /** The enum entries in the body that starts at [from], each with its offset. */
    private fun entries(code: String, from: Int): List<Pair<Int, String>> {
        val found = mutableListOf<Pair<Int, String>>()
        var depth = 0
        var start = from
        for (i in from until code.length) {
            val char = code[i]
            val isEnd = depth == 0 && (char == ';' || char == '}')
            if (isEnd || (depth == 0 && char == ',')) {
                found += start to code.substring(start, i)
                start = i + 1
            }
            if (isEnd) break
            if (char in "({[") depth++
            if (char in ")}]") depth--
        }
        return found
    }

    private fun initBeforeProperty(code: String): List<Pair<Int, String>> {
        class Scope(val isType: Boolean, val outerParens: Int, val outerHeaderStart: Int, var hasInit: Boolean = false)

        val found = mutableListOf<Pair<Int, String>>()
        val scopes = ArrayDeque<Scope>()
        var parens = 0
        var headerStart = 0
        var isLineStart = true
        code.forEachIndexed { i, char ->
            if (isLineStart && !char.isWhitespace()) {
                isLineStart = false
                val scope = scopes.lastOrNull()
                if (scope != null && scope.isType && parens == 0) {
                    val line = code.substring(i).lineSequence().first()
                    if (INIT_BLOCK.matches(line)) scope.hasInit = true
                    if (scope.hasInit && PROPERTY.matches(ANNOTATION.replace(line, "").trimStart())) found += i to "move this property above the init block"
                }
            }
            when (char) {
                '\n' -> isLineStart = true
                '(' -> parens++
                ')' -> parens--
                '{' -> {
                    val isType = parens == 0 && TYPE_KEYWORD.containsMatchIn(code.substring(headerStart, i))
                    scopes.addLast(Scope(isType, parens, headerStart))
                    parens = 0
                    headerStart = i + 1
                }
                '}' -> {
                    val closed = scopes.removeLastOrNull()
                    parens = closed?.outerParens ?: 0
                    // After a lambda in parentheses the header it stands in goes on.
                    headerStart = if (closed != null && parens > 0) closed.outerHeaderStart else i + 1
                }
            }
        }
        return found
    }

    /** [source] with comments, strings, characters and names in backticks blanked out, so offsets and lines stay the same. */
    private fun withoutTextAndComments(source: String): String {
        val out = StringBuilder(source)
        var i = 0

        fun blank(end: Int) {
            while (i < end && i < source.length) {
                if (source[i] != '\n') out[i] = ' '
                i++
            }
        }

        fun commentEnd(): Int {
            var depth = 0
            var at = i
            while (at < source.length) {
                when {
                    source.startsWith("/*", at) -> {
                        depth++
                        at += 2
                    }
                    source.startsWith("*/", at) -> {
                        depth--
                        at += 2
                        if (depth == 0) return at
                    }
                    else -> at++
                }
            }
            return at
        }

        /** The end of the name in backticks at [from], such as that of a test. It may hold a quote that opens nothing. */
        fun nameEnd(from: Int): Int = source.indexOf('`', from + 1).let { if (it < 0) from + 1 else it + 1 }

        /** The end of the character at [from], or of its quote alone when the line has no closing one. */
        fun characterEnd(from: Int): Int {
            val close = source.indexOf('\'', if (source.getOrNull(from + 1) == '\\') from + 3 else from + 2)
            return if (close < 0 || '\n' in source.substring(from, close)) from + 1 else close + 1
        }

        fun textEnd(from: Int): Int {
            val quote = if (source.startsWith("\"\"\"", from)) "\"\"\"" else "\""
            var at = from + quote.length
            while (at < source.length) {
                when {
                    source.startsWith(quote, at) -> {
                        at += quote.length
                        // A raw string may end with extra quotes that belong to its text.
                        while (quote.length == 3 && at < source.length && source[at] == '"') at++
                        return at
                    }
                    quote.length == 1 && source[at] == '\\' -> at += 2
                    source[at] == '$' && source.getOrNull(at + 1) == '{' -> {
                        var depth = 0
                        at++
                        do {
                            when (source[at]) {
                                '{' -> depth++
                                '}' -> depth--
                                '"' -> at = textEnd(at) - 1
                                '\'' -> at = characterEnd(at) - 1
                                '`' -> at = nameEnd(at) - 1
                            }
                            at++
                        } while (depth > 0 && at < source.length)
                    }
                    else -> at++
                }
            }
            return at
        }

        while (i < source.length) {
            when {
                source.startsWith("//", i) -> blank(source.indexOf('\n', i).let { if (it < 0) source.length else it })
                source.startsWith("/*", i) -> blank(commentEnd())
                source[i] == '"' -> blank(textEnd(i))
                source[i] == '`' -> blank(nameEnd(i))
                source[i] == '\'' -> blank(characterEnd(i))
                else -> i++
            }
        }
        return out.toString()
    }
}
