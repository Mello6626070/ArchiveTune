package moe.rukamori.archivetune.watchdogs.ui

import androidx.compose.ui.unit.dp
import moe.rukamori.archivetune.constants.AppBarHeight
import moe.rukamori.archivetune.musicrecognition.MusicRecognitionRoute
import moe.rukamori.archivetune.ui.screens.MoodAndGenresButtonHeight
import moe.rukamori.archivetune.ui.screens.podcast.PodcastRoute
import moe.rukamori.archivetune.ui.screens.settings.SettingsDimensions
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.ui.components.formatWatchDogsHeaderTitle
import moe.rukamori.archivetune.watchdogs.ui.components.formatWatchDogsSwitchLabel
import moe.rukamori.archivetune.watchdogs.ui.components.selectWatchDogsMoodAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchDogsRemainingScreensTest {
    @Test
    fun resolveInterceptedSystemRoute_mapsAllSixInterceptedRoutes() {
        assertEquals(
            InterceptedSystemRoute.Album("MPREb_testAlbum"),
            resolveInterceptedSystemRoute(
                route = "album/{albumId}",
                albumId = "MPREb_testAlbum",
            ),
        )
        assertEquals(
            InterceptedSystemRoute.Artist("UCtestArtist"),
            resolveInterceptedSystemRoute(
                route = "artist/{artistId}",
                artistId = "UCtestArtist",
            ),
        )
        assertEquals(
            InterceptedSystemRoute.Playlist("VLPLtestOnline", isLocal = false),
            resolveInterceptedSystemRoute(
                route = "online_playlist/{playlistId}",
                playlistId = "VLPLtestOnline",
            ),
        )
        assertEquals(
            InterceptedSystemRoute.Playlist("local_42", isLocal = true),
            resolveInterceptedSystemRoute(
                route = "local_playlist/{playlistId}",
                playlistId = "local_42",
            ),
        )
        assertEquals(
            InterceptedSystemRoute.Podcast("MPSPtestPodcast"),
            resolveInterceptedSystemRoute(
                route = PodcastRoute,
                browseId = "MPSPtestPodcast",
            ),
        )
        assertEquals(
            InterceptedSystemRoute.MusicRecognition,
            resolveInterceptedSystemRoute(route = MusicRecognitionRoute),
        )
    }

    @Test
    fun resolveInterceptedSystemRoute_handlesNullBlankAndNonInterceptedRoutes() {
        assertEquals(InterceptedSystemRoute.Idle, resolveInterceptedSystemRoute(route = null))
        assertEquals(InterceptedSystemRoute.Idle, resolveInterceptedSystemRoute(route = "watchdogs_idle"))

        assertEquals(
            InterceptedSystemRoute.Dismiss,
            resolveInterceptedSystemRoute(route = "album/{albumId}", albumId = null),
        )
        assertEquals(
            InterceptedSystemRoute.Dismiss,
            resolveInterceptedSystemRoute(route = "artist/{artistId}", artistId = "   "),
        )
        assertEquals(
            InterceptedSystemRoute.Dismiss,
            resolveInterceptedSystemRoute(route = "online_playlist/{playlistId}", playlistId = ""),
        )
        assertEquals(
            InterceptedSystemRoute.Dismiss,
            resolveInterceptedSystemRoute(route = "local_playlist/{playlistId}", playlistId = null),
        )
        assertEquals(
            InterceptedSystemRoute.Dismiss,
            resolveInterceptedSystemRoute(route = PodcastRoute, browseId = ""),
        )

        assertEquals(InterceptedSystemRoute.SystemOverlay, resolveInterceptedSystemRoute(route = "settings"))
        assertEquals(InterceptedSystemRoute.SystemOverlay, resolveInterceptedSystemRoute(route = "stats"))
        assertEquals(InterceptedSystemRoute.SystemOverlay, resolveInterceptedSystemRoute(route = "charts"))
        assertEquals(InterceptedSystemRoute.SystemOverlay, resolveInterceptedSystemRoute(route = ""))
    }

    @Test
    fun formatWatchDogsHeaderTitle_uppercasesAndTrimsUsingRootLocale() {
        assertEquals("SETTINGS", formatWatchDogsHeaderTitle("settings"))
        assertEquals("AUDIO & PLAYBACK", formatWatchDogsHeaderTitle("  Audio & Playback  "))
        assertEquals("PRIVACY & SECURITY", formatWatchDogsHeaderTitle("privacy & security"))
        assertEquals("", formatWatchDogsHeaderTitle("   "))
    }

    @Test
    fun formatWatchDogsSwitchLabel_returnsOnAndOff() {
        assertEquals("ON", formatWatchDogsSwitchLabel(true))
        assertEquals("OFF", formatWatchDogsSwitchLabel(false))
    }

    @Test
    fun selectWatchDogsMoodAccent_cyclesHudPaletteAndHandlesNegativeValues() {
        val allowed =
            setOf(
                WatchDogsTokens.CtOsCyan,
                WatchDogsTokens.DedSecMint,
                WatchDogsTokens.SignalOrange,
            )
        assertEquals(WatchDogsTokens.CtOsCyan, selectWatchDogsMoodAccent(0L))
        assertEquals(WatchDogsTokens.DedSecMint, selectWatchDogsMoodAccent(1L))
        assertEquals(WatchDogsTokens.SignalOrange, selectWatchDogsMoodAccent(2L))
        assertEquals(WatchDogsTokens.CtOsCyan, selectWatchDogsMoodAccent(3L))
        assertTrue(selectWatchDogsMoodAccent(-1L) in allowed)
        assertTrue(selectWatchDogsMoodAccent(Long.MIN_VALUE) in allowed)
    }

    @Test
    fun hudDimensions_matchWatchDogsSpecConstants() {
        assertEquals(44.dp, AppBarHeight)
        assertEquals(0.dp, SettingsDimensions.GroupCardCornerRadius)
        assertEquals(0.dp, SettingsDimensions.BannerCardCornerRadius)
        assertEquals(72.dp, MoodAndGenresButtonHeight)
    }
}
