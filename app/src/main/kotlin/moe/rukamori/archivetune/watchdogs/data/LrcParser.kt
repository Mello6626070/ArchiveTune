package moe.rukamori.archivetune.watchdogs.data

data class LyricWord(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val isBackground: Boolean = false,
)

data class LyricLine(
    val timestampMs: Long,
    val text: String,
    val isSynced: Boolean = timestampMs >= 0L,
    val isTtml: Boolean = false,
    val endTimestampMs: Long = -1L,
    val words: List<LyricWord> = emptyList(),
    val translation: String? = null,
    val romanization: String? = null,
    val isInstrumental: Boolean = false,
    val agent: String? = null,
)

/**
 * Parses LRC timestamped lyrics, sanitizes markup/markdown formatting,
 * and runs binary search for active playback line lookup.
 */
object LrcParser {
    private val timestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val inlineWordTimingRegex = Regex("""<(\d{1,3}):(\d{2})(?:[.:](\d{2,3}))?>|<\d{1,8}(?:,\d{1,8})?>|\(\d{1,8},\d{1,8}(?:,\d{1,8})?\)""")
    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val markdownLinkRegex = Regex("""\[([^\]]+)]\([^)]+\)""")
    private val markdownHeadingRegex = Regex("""^\s{0,3}#{1,6}\s+""")
    private val markdownQuoteRegex = Regex("""^\s*>\s?""")
    private val markdownStarItalicRegex = Regex("""(?<!\w)\*([^*]+)\*(?!\w)""")
    private val markdownUnderscoreItalicRegex = Regex("""(?<!\w)_([^_]+)_(?!\w)""")
    private val whitespaceRegex = Regex("""\s+""")

    fun stripFormatting(text: String): String {
        if (text.isBlank()) return ""
        var cleaned = text
            .replace(inlineWordTimingRegex, "")
            .replace(htmlTagRegex, "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .replace(markdownLinkRegex, "$1")
            .replace(markdownHeadingRegex, "")
            .replace(markdownQuoteRegex, "")
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
        cleaned = markdownStarItalicRegex.replace(cleaned, "$1")
        cleaned = markdownUnderscoreItalicRegex.replace(cleaned, "$1")
        return cleaned.replace(whitespaceRegex, " ").trim()
    }

    fun parse(rawText: String): List<LyricLine> {
        if (rawText.isBlank()) return emptyList()
        val parsed = mutableListOf<LyricLine>()

        rawText.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("```")) return@forEach
            val matches = timestampRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) return@forEach

            val text = stripFormatting(timestampRegex.replace(trimmed, ""))
            if (text.isEmpty()) return@forEach

            matches.forEach { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: return@forEach
                val seconds = match.groupValues[2].toLongOrNull() ?: return@forEach
                val fracRaw = match.groupValues[3]
                val millis = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val totalMs = (minutes * 60_000L) + (seconds * 1_000L) + millis
                parsed += LyricLine(timestampMs = totalMs, text = text, isSynced = true)
            }
        }

        return parsed.sortedBy { it.timestampMs }
    }

    fun findActiveIndex(
        lines: List<LyricLine>,
        positionMs: Long,
        leadMs: Long = 0L,
    ): Int {
        if (lines.isEmpty() || lines.none { it.isSynced }) return -1
        val targetMs = (positionMs + leadMs).coerceAtLeast(0L)
        if (targetMs < lines.first().timestampMs) return -1
        var low = 0
        var high = lines.lastIndex
        var result = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timestampMs <= targetMs) {
                result = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return result
    }
}
