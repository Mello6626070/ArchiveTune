package moe.rukamori.archivetune.watchdogs.data

object TrackArtworkLogic {
    private const val MAX_ARTWORK_DIM_PX = 1024

    private val whRegex = Regex("""(w)(\d+)(-h)(\d+)""")
    private val sParamRegex = Regex("""=s\d+(-s\d+)*""")
    private val ytimgRegex = Regex("""^(https?://i\.ytimg\.com/vi/[a-zA-Z0-9_-]{11}/)(maxresdefault|hq720|sddefault|hqdefault|mqdefault|default)(\.jpg.*)$""", RegexOption.IGNORE_CASE)

    fun memoryCacheKey(trackId: Long): String = "track_artwork_$trackId"

    fun cacheKeyForModel(model: Any?, trackId: Long = 0L): String {
        val raw = model?.toString()?.trim().orEmpty()
        return if (raw.isNotEmpty()) "artwork_${trackId}_$raw" else memoryCacheKey(trackId)
    }

    fun upgradeArtworkUrl(
        url: String?,
        targetDimPx: Int = MAX_ARTWORK_DIM_PX,
    ): String? {
        val trimmed = url?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val dim = targetDimPx.coerceIn(64, MAX_ARTWORK_DIM_PX)

        val lower = trimmed.lowercase()
        if (lower.contains("googleusercontent.com") || lower.contains("ggpht.com")) {
            whRegex.find(trimmed)?.let { match ->
                return trimmed.replaceRange(match.range, "w$dim-h$dim")
            }
            sParamRegex.find(trimmed)?.let { match ->
                return trimmed.replaceRange(match.range, "=s$dim")
            }
            return trimmed
        }

        ytimgRegex.matchEntire(trimmed)?.let { match ->
            val prefix = match.groupValues[1]
            val variant = match.groupValues[2].lowercase()
            val suffix = match.groupValues[3]
            val targetVariant =
                when {
                    dim >= 544 && (variant == "default" || variant == "mqdefault" || variant == "hqdefault") -> "hq720"
                    dim < 544 && (variant == "default" || variant == "mqdefault") -> "hqdefault"
                    else -> variant
                }
            return "$prefix$targetVariant$suffix"
        }

        return trimmed
    }

    fun nextYtimgFallbackUrl(url: String?): String? {
        val trimmed = url?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val match = ytimgRegex.matchEntire(trimmed) ?: return null
        val prefix = match.groupValues[1]
        val variant = match.groupValues[2].lowercase()
        val suffix = match.groupValues[3]
        val nextVariant =
            when (variant) {
                "maxresdefault" -> "hq720"
                "hq720" -> "hqdefault"
                "hqdefault" -> "mqdefault"
                "mqdefault" -> "default"
                else -> return null
            }
        return "$prefix$nextVariant$suffix"
    }

    fun shouldUseAlbumArtFallback(albumId: Long, album: String): Boolean {
        if (albumId <= 0L) return false
        val normalized = album.trim()
        return normalized.isNotEmpty() && !normalized.equals("Unknown Album", ignoreCase = true)
    }

    fun computeSampleSize(width: Int, height: Int, maxDimPx: Int = MAX_ARTWORK_DIM_PX): Int {
        if (width <= 0 || height <= 0 || maxDimPx <= 0) return 1
        var sample = 1
        while ((width / sample) > maxDimPx || (height / sample) > maxDimPx) {
            sample *= 2
        }
        return sample
    }
}
