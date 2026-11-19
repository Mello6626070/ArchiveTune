package moe.rukamori.archivetune.watchdogs.data

import moe.rukamori.archivetune.db.entities.Album
import moe.rukamori.archivetune.db.entities.Artist
import moe.rukamori.archivetune.db.entities.Playlist
import moe.rukamori.archivetune.db.entities.PodcastEntity
import moe.rukamori.archivetune.db.entities.Song
import moe.rukamori.archivetune.equalizer.EqualizerConfiguration
import moe.rukamori.archivetune.innertube.models.AlbumItem
import moe.rukamori.archivetune.innertube.models.ArtistItem
import moe.rukamori.archivetune.innertube.models.EpisodeItem
import moe.rukamori.archivetune.innertube.models.PlaylistItem
import moe.rukamori.archivetune.innertube.models.PodcastItem
import moe.rukamori.archivetune.innertube.models.SongItem
import moe.rukamori.archivetune.models.MediaMetadata
import moe.rukamori.archivetune.utils.isLocalMediaId
import java.time.ZoneOffset

data class EqualizerBandUi(
    val index: Short,
    val centerFreqHz: Int,
    val levelMb: Short,
)

data class EqualizerUiState(
    val isSupported: Boolean = true,
    val isEnabled: Boolean = false,
    val minBandLevelMb: Short = -1500,
    val maxBandLevelMb: Short = 1500,
    val bands: List<EqualizerBandUi> = emptyList(),
    val presets: List<String> = emptyList(),
    val selectedPresetIndex: Int = -1,
    val bassStrength: Int = 0,
) {
    val summaryLabel: String
        get() = when {
            !isSupported -> "HAL N/A"
            !isEnabled -> "DSP OFF"
            bassStrength > 0 -> "BASS +${bassStrength / 100}dB"
            selectedPresetIndex in presets.indices -> presets[selectedPresetIndex].uppercase()
            else -> "EQ ON"
        }
}

object ArchiveTuneTrackMapper {
    fun stableLongId(rawId: String): Long {
        rawId.toLongOrNull()?.let { return it }
        return rawId.hashCode().toLong()
    }

    fun fromSong(
        song: Song,
        folderInfo: Pair<String, String>? = null,
    ): TrackEntity {
        val entity = song.song
        val artistNames = song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
        val albumTitle = song.album?.title ?: entity.albumName.orEmpty().ifBlank { "Unknown Album" }
        val format = song.format
        val (folderPath, folderName) = folderInfo ?: ("/" to if (entity.isLocal) "Local Audio" else "Stream")
        val addedSec = (entity.inLibrary ?: entity.dateModified)?.toEpochSecond(ZoneOffset.UTC) ?: 0L
        return TrackEntity(
            id = stableLongId(entity.id),
            title = entity.title,
            artist = artistNames,
            album = albumTitle,
            albumId = stableLongId(entity.albumId ?: albumTitle),
            durationMs = if (entity.duration > 0) entity.duration * 1000L else 0L,
            contentUri = if (entity.isLocal) entity.id else "",
            filePath = if (entity.isLocal) folderPath else "",
            folderPath = folderPath,
            folderName = folderName,
            mimeType = format?.mimeType ?: if (entity.isLocal) "audio/*" else "audio/opus",
            bitrateKbps = ((format?.bitrate ?: 0) / 1000).coerceAtLeast(0),
            dateAddedSec = addedSec,
            isFavorite = entity.liked,
            playCount = (entity.totalPlayTime / 60_000L).toInt(),
            lastPlayedAt = 0L,
            archiveId = entity.id,
            thumbnailUrl = entity.thumbnailUrl,
            isLocal = entity.isLocal || entity.id.isLocalMediaId(),
            sourceSong = song,
        )
    }

    fun fromSongItem(item: SongItem): TrackEntity {
        val artistNames = item.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
        val albumTitle = item.album?.name.orEmpty().ifBlank { "Single" }
        return TrackEntity(
            id = stableLongId(item.id),
            title = item.title,
            artist = artistNames,
            album = albumTitle,
            albumId = stableLongId(item.album?.id ?: albumTitle),
            durationMs = (item.duration ?: 0) * 1000L,
            contentUri = "",
            filePath = "",
            folderPath = "/yt",
            folderName = "YouTube Music",
            mimeType = "audio/opus",
            bitrateKbps = 160,
            dateAddedSec = 0L,
            isFavorite = false,
            archiveId = item.id,
            thumbnailUrl = item.thumbnail,
            isLocal = false,
            sourceSongItem = item,
        )
    }

    fun fromMediaMetadata(
        metadata: MediaMetadata,
        isFavorite: Boolean = metadata.liked,
        mimeType: String = if (metadata.id.isLocalMediaId()) "audio/*" else "audio/opus",
        bitrateKbps: Int = 0,
    ): TrackEntity {
        val artistNames = metadata.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
        val albumTitle = metadata.album?.title.orEmpty().ifBlank { "Unknown Album" }
        return TrackEntity(
            id = stableLongId(metadata.id),
            title = metadata.title,
            artist = artistNames,
            album = albumTitle,
            albumId = stableLongId(metadata.album?.id ?: albumTitle),
            durationMs = if (metadata.duration > 0) metadata.duration * 1000L else 0L,
            contentUri = if (metadata.id.isLocalMediaId()) metadata.id else "",
            filePath = "",
            folderPath = "/",
            folderName = if (metadata.id.isLocalMediaId()) "Local Audio" else "Stream",
            mimeType = mimeType,
            bitrateKbps = bitrateKbps,
            dateAddedSec = 0L,
            isFavorite = isFavorite,
            archiveId = metadata.id,
            thumbnailUrl = metadata.thumbnailUrl,
            isLocal = metadata.id.isLocalMediaId(),
        )
    }

    fun fromEpisodeItem(item: EpisodeItem): TrackEntity {
        val podcastName = item.podcast?.name?.ifBlank { "Podcast" } ?: "Podcast"
        return TrackEntity(
            id = stableLongId(item.id),
            title = item.title,
            artist = podcastName,
            album = item.dateText ?: "Episode",
            albumId = stableLongId(item.podcast?.id ?: podcastName),
            durationMs = (item.duration ?: 0) * 1000L,
            contentUri = "",
            filePath = "",
            folderPath = "/podcast",
            folderName = "Podcasts",
            mimeType = "audio/opus",
            bitrateKbps = 128,
            dateAddedSec = 0L,
            isFavorite = false,
            archiveId = item.id,
            thumbnailUrl = item.thumbnail,
            isLocal = false,
            sourceEpisodeItem = item,
        )
    }

    fun fromAlbum(album: Album): AlbumSummary =
        AlbumSummary(
            albumId = stableLongId(album.id),
            album = album.title,
            artist = album.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" },
            trackCount = album.album.songCount,
            archiveId = album.id,
            thumbnailUrl = album.thumbnailUrl,
            year = album.album.year,
            sourceAlbum = album,
        )

    fun fromAlbumItem(item: AlbumItem): AlbumSummary =
        AlbumSummary(
            albumId = stableLongId(item.id),
            album = item.title,
            artist = item.artists.orEmpty().joinToString(", ") { it.name }.ifBlank { "YouTube Music" },
            trackCount = 0,
            archiveId = item.id,
            thumbnailUrl = item.thumbnail,
            year = item.year,
            sourceAlbumItem = item,
        )

    fun fromArtist(artist: Artist): ArtistSummary =
        ArtistSummary(
            artist = artist.title,
            trackCount = artist.songCount,
            fallbackAlbumId = null,
            archiveId = artist.id,
            thumbnailUrl = artist.thumbnailUrl,
            sourceArtist = artist,
        )

    fun fromArtistItem(item: ArtistItem): ArtistSummary =
        ArtistSummary(
            artist = item.title,
            trackCount = 0,
            fallbackAlbumId = null,
            archiveId = item.id,
            thumbnailUrl = item.thumbnail,
            subscriberCountText = item.monthlyListenerCountText ?: item.subscriberCountText,
            sourceArtistItem = item,
        )

    fun fromPodcast(podcast: PodcastEntity): PodcastSummary =
        PodcastSummary(
            id = stableLongId(podcast.browseId),
            browseId = podcast.browseId,
            playlistId = podcast.playlistId,
            title = podcast.title,
            author = podcast.authorName.orEmpty().ifBlank { "Podcast" },
            thumbnailUrl = podcast.thumbnailUrl,
            isSaved = podcast.isSaved,
            sourcePodcast = podcast,
        )

    fun fromPodcastItem(item: PodcastItem): PodcastSummary =
        PodcastSummary(
            id = stableLongId(item.browseId),
            browseId = item.browseId,
            playlistId = item.playlistId,
            title = item.title,
            author = item.author?.name.orEmpty().ifBlank { "Podcast" },
            thumbnailUrl = item.thumbnail,
            isSaved = false,
            sourcePodcastItem = item,
        )

    fun fromPlaylist(playlist: Playlist): PlaylistSummary =
        PlaylistSummary(
            id = stableLongId(playlist.id),
            name = playlist.title,
            trackCount = playlist.songCount,
            archiveId = playlist.id,
            thumbnailUrl = playlist.thumbnails.firstOrNull(),
            browseId = playlist.playlist.browseId,
            isLocal = playlist.playlist.isLocal,
            sourcePlaylist = playlist,
        )

    fun fromPlaylistItem(item: PlaylistItem): PlaylistSummary =
        PlaylistSummary(
            id = stableLongId(item.id),
            name = item.title,
            trackCount = 0,
            archiveId = item.id,
            thumbnailUrl = item.thumbnail,
            browseId = item.id,
            isLocal = false,
            sourcePlaylistItem = item,
        )

    fun toEqualizerUiState(config: EqualizerConfiguration): EqualizerUiState {
        val capabilities = config.capabilities
        if (capabilities == null || capabilities.bandCount <= 0) {
            return EqualizerUiState(
                isSupported = false,
                isEnabled = config.settings.enabled,
                bassStrength = config.settings.bassBoostStrength,
            )
        }
        val selectedPresetIdx =
            if (config.selectedProfileId.startsWith("system:")) {
                config.selectedProfileId.removePrefix("system:").toIntOrNull() ?: -1
            } else {
                -1
            }
        val bands =
            (0 until capabilities.bandCount).map { idx ->
                EqualizerBandUi(
                    index = idx.toShort(),
                    centerFreqHz = capabilities.centerFreqHz.getOrElse(idx) { 1000 }.coerceAtLeast(1),
                    levelMb = config.settings.bandLevelsMb.getOrElse(idx) { 0 }.toShort(),
                )
            }
        return EqualizerUiState(
            isSupported = true,
            isEnabled = config.settings.enabled,
            minBandLevelMb = capabilities.minBandLevelMb.toShort(),
            maxBandLevelMb = capabilities.maxBandLevelMb.toShort(),
            bands = bands,
            presets = capabilities.systemPresets,
            selectedPresetIndex = selectedPresetIdx,
            bassStrength = config.settings.bassBoostStrength,
        )
    }
}
