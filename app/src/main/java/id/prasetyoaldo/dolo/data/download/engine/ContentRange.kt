package id.prasetyoaldo.dolo.data.download.engine

data class ContentRange(
    val start: Long?,
    val end: Long?,
    val total: Long?,
)

object ContentRangeParser {
    private val pattern = Regex("""^bytes\s+(\d+)-(\d+)/(\d+|\*)$""", RegexOption.IGNORE_CASE)
    private val unsatisfiedPattern = Regex("""^bytes\s+\*/(\d+|\*)$""", RegexOption.IGNORE_CASE)

    fun parse(value: String?): ContentRange? {
        val raw = value?.trim().orEmpty()
        if (raw.isEmpty()) return null

        pattern.matchEntire(raw)?.let { match ->
            val start = match.groupValues[1].toLongOrNull() ?: return null
            val end = match.groupValues[2].toLongOrNull() ?: return null
            val totalRaw = match.groupValues[3]
            val total = if (totalRaw == "*") null else totalRaw.toLongOrNull() ?: return null
            if (start < 0 || end < start || (total != null && end >= total)) return null
            return ContentRange(start, end, total)
        }

        unsatisfiedPattern.matchEntire(raw)?.let { match ->
            val totalRaw = match.groupValues[1]
            val total = if (totalRaw == "*") null else totalRaw.toLongOrNull() ?: return null
            return ContentRange(start = null, end = null, total = total)
        }
        return null
    }
}
