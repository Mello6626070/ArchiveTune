package moe.rukamori.archivetune.watchdogs.data

/**
 * Parses raw artist metadata into individual artist names.
 */
object ArtistParser {
    private const val UNKNOWN_ARTIST = "Unknown Artist"

    private val PROTECTED_NAMES = listOf(
        "Crosby, Stills, Nash & Young",
        "Florence + The Machine",
        "Shirebound & Busking",
        "Blood, Sweat & Tears",
        "Earth, Wind & Fire",
        "Simon & Garfunkel",
        "Kool & The Gang",
        "Mumford & Sons",
        "Above & Beyond",
        "Hall & Oates",
        "AC/DC",
    )

    private val PARENTHESIS_FEATURE_REGEX = Regex(
        """\s*[\(\[]\s*(?:feat|ft|featuring)\.?\s+(.+?)\s*[\)\]]""",
        RegexOption.IGNORE_CASE,
    )

    private val SEPARATORS_REGEX = Regex(
        """(?i)\s*(?:;\s*|/\s*|,\s*|\s+&\s+|\s*\+\s*|\b(?:featuring|versus)\b\s*|\b(?:feat|ft|vs)\.?\s*)""",
    )

    fun parse(rawArtist: String): List<String> {
        val trimmed = rawArtist.trim()
        if (trimmed.isEmpty() ||
            trimmed.equals("<unknown>", ignoreCase = true) ||
            trimmed.equals(UNKNOWN_ARTIST, ignoreCase = true)
        ) {
            return listOf(UNKNOWN_ARTIST)
        }

        val placeholderMap = mutableMapOf<String, String>()
        var working = trimmed

        PROTECTED_NAMES.forEachIndexed { index, name ->
            val placeholder = "__PROTECTED_ARTIST_${index}__"
            val pattern = Regex("""(?i)(?<![a-zA-Z0-9])${Regex.escape(name)}(?![a-zA-Z0-9])""")
            if (pattern.containsMatchIn(working)) {
                placeholderMap[placeholder] = name
                working = working.replace(pattern, placeholder)
            }
        }

        working = working.replace(PARENTHESIS_FEATURE_REGEX) { matchResult ->
            "; " + matchResult.groupValues[1]
        }

        val tokens = working.split(SEPARATORS_REGEX)
        val artists = mutableListOf<String>()
        val seen = mutableSetOf<String>()

        for (token in tokens) {
            var cleaned = token.trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")
                .trim()

            for ((placeholder, original) in placeholderMap) {
                if (cleaned.contains(placeholder)) {
                    cleaned = cleaned.replace(placeholder, original)
                }
            }

            if (cleaned.isNotEmpty()) {
                val lowerKey = cleaned.lowercase()
                if (seen.add(lowerKey)) {
                    artists.add(cleaned)
                }
            }
        }

        return if (artists.isEmpty()) {
            listOf(UNKNOWN_ARTIST)
        } else {
            artists
        }
    }
}
