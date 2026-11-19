package moe.rukamori.archivetune.watchdogs.data

import moe.rukamori.archivetune.db.entities.Album
import moe.rukamori.archivetune.db.entities.Artist
import moe.rukamori.archivetune.db.entities.Playlist
import moe.rukamori.archivetune.db.entities.PodcastEntity
import moe.rukamori.archivetune.db.entities.Song
import moe.rukamori.archivetune.innertube.models.AlbumItem
import moe.rukamori.archivetune.innertube.models.ArtistItem
import moe.rukamori.archivetune.innertube.models.EpisodeItem
import moe.rukamori.archivetune.innertube.models.PlaylistItem
import moe.rukamori.archivetune.innertube.models.PodcastItem
import moe.rukamori.archivetune.innertube.models.SongItem

data class TrackEntity(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: String,
    val filePath: String,
    val folderPath: String,
    val folderName: String,
    val mimeType: String,
    val bitrateKbps: Int,
    val dateAddedSec: Long,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val archiveId: String = id.toString(),
    val thumbnailUrl: String? = null,
    val isLocal: Boolean = true,
    val sourceSong: Song? = null,
    val sourceSongItem: SongItem? = null,
    val sourceEpisodeItem: EpisodeItem? = null,
)

data class AlbumSummary(
    val albumId: Long,
    val album: String,
    val artist: String,
    val trackCount: Int,
    val archiveId: String = albumId.toString(),
    val thumbnailUrl: String? = null,
    val year: Int? = null,
    val sourceAlbum: Album? = null,
    val sourceAlbumItem: AlbumItem? = null,
)

data class ArtistSummary(
    val artist: String,
    val trackCount: Int,
    val fallbackAlbumId: Long? = null,
    val archiveId: String = artist,
    val thumbnailUrl: String? = null,
    val subscriberCountText: String? = null,
    val sourceArtist: Artist? = null,
    val sourceArtistItem: ArtistItem? = null,
)

data class FolderSummary(
    val folderPath: String,
    val folderName: String,
    val trackCount: Int,
)

data class PlaylistSummary(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val archiveId: String = id.toString(),
    val thumbnailUrl: String? = null,
    val browseId: String? = null,
    val isLocal: Boolean = true,
    val sourcePlaylist: Playlist? = null,
    val sourcePlaylistItem: PlaylistItem? = null,
)

data class PodcastSummary(
    val id: Long,
    val browseId: String,
    val playlistId: String? = null,
    val title: String,
    val author: String = "Podcast",
    val thumbnailUrl: String? = null,
    val isSaved: Boolean = false,
    val sourcePodcast: PodcastEntity? = null,
    val sourcePodcastItem: PodcastItem? = null,
)
