package id.prasetyoaldo.dolo.data.url

object UrlCandidateExtractor {
    const val MAX_INPUT_LENGTH = 8_192
    const val MAX_CANDIDATES = 12

    private val candidatePattern = Regex(
        pattern = """(?i)\b(?:[a-z][a-z0-9+.-]*://|javascript:|data:|file:|content:|intent:|about:)[^\s<>"']+|\bwww\.[^\s<>"']+""",
    )

    fun extract(input: String): List<String> {
        return candidatePattern.findAll(input)
            .map { match -> trimTrailingPunctuation(match.value) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_CANDIDATES)
            .toList()
    }

    private fun trimTrailingPunctuation(value: String): String {
        var result = value
        while (result.isNotEmpty()) {
            val last = result.last()
            when {
                last in charArrayOf('.', ',', ';', ':', '!', '?', '\'', '"') -> {
                    result = result.dropLast(1)
                }

                last == ')' && result.count { it == '(' } < result.count { it == ')' } -> {
                    result = result.dropLast(1)
                }

                last == ']' && result.count { it == '[' } < result.count { it == ']' } -> {
                    result = result.dropLast(1)
                }

                last == '}' && result.count { it == '{' } < result.count { it == '}' } -> {
                    result = result.dropLast(1)
                }

                else -> return result
            }
        }
        return result
    }
}
