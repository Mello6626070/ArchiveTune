package moe.rukamori.archivetune.watchdogs.data

/**
 * Serializes and parses UTF-8 .m3u8 playlist files against library tracks.
 */
object M3uManager {
    fun serialize(tracks: List<TrackEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("#EXTM3U")
        tracks.forEach { track ->
            val seconds = (track.durationMs / 1000L).coerceAtLeast(0L)
            sb.appendLine("#EXTINF:$seconds,${track.artist} - ${track.title}")
            sb.appendLine(track.filePath.ifBlank { track.contentUri.ifBlank { track.archiveId } })
        }
        return sb.toString()
    }

    fun parseEntries(rawM3u: String): List<String> =
        rawM3u.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith('#') }
            .toList()

    fun matchTracks(entries: List<String>, libraryTracks: List<TrackEntity>): List<TrackEntity> {
        if (entries.isEmpty() || libraryTracks.isEmpty()) return emptyList()
        val byPath = libraryTracks.associateBy { it.filePath }
        val byUri = libraryTracks.associateBy { it.contentUri }
        val byArchiveId = libraryTracks.associateBy { it.archiveId }

        return entries.mapNotNull { entry ->
            val normalized = entry.replace('\\', '/')
            byPath[normalized]
                ?: byUri[normalized]
                ?: byArchiveId[normalized]
                ?: libraryTracks.firstOrNull { track ->
                    track.filePath.isNotBlank() &&
                        (track.filePath.endsWith("/$normalized") || track.filePath.endsWith(normalized))
                }
        }
    }
}
