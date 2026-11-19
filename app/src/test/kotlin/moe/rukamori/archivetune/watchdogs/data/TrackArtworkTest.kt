package moe.rukamori.archivetune.watchdogs.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackArtworkTest {
    @Test
    fun shouldUseAlbumArtFallback_rejectsUnknownAndInvalidAlbums() {
        assertFalse(TrackArtworkLogic.shouldUseAlbumArtFallback(0L, "Real Album"))
        assertFalse(TrackArtworkLogic.shouldUseAlbumArtFallback(-1L, "Real Album"))
        assertFalse(TrackArtworkLogic.shouldUseAlbumArtFallback(42L, ""))
        assertFalse(TrackArtworkLogic.shouldUseAlbumArtFallback(42L, "   "))
        assertFalse(TrackArtworkLogic.shouldUseAlbumArtFallback(42L, "Unknown Album"))
        assertFalse(TrackArtworkLogic.shouldUseAlbumArtFallback(42L, "unknown album"))
        assertTrue(TrackArtworkLogic.shouldUseAlbumArtFallback(42L, "Soundtrack OST"))
    }

    @Test
    fun memoryCacheKey_andCacheKeyForModel_distinguishUrlsAndTracks() {
        assertNotEquals(
            TrackArtworkLogic.memoryCacheKey(1L),
            TrackArtworkLogic.memoryCacheKey(2L),
        )
        assertNotEquals(
            TrackArtworkLogic.cacheKeyForModel("https://lh3.googleusercontent.com/abc=w120-h120", 1L),
            TrackArtworkLogic.cacheKeyForModel("https://lh3.googleusercontent.com/abc=w1024-h1024", 1L),
        )
    }

    @Test
    fun upgradeArtworkUrl_upscalesSmallYouTubeAndGoogleCdnUrls() {
        assertEquals(
            "https://lh3.googleusercontent.com/img123=w1024-h1024-l90-rj",
            TrackArtworkLogic.upgradeArtworkUrl("https://lh3.googleusercontent.com/img123=w60-h60-l90-rj", 1024),
        )
        assertEquals(
            "https://lh3.googleusercontent.com/img123=s544-c",
            TrackArtworkLogic.upgradeArtworkUrl("https://lh3.googleusercontent.com/img123=s120-c", 544),
        )
        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/hq720.jpg",
            TrackArtworkLogic.upgradeArtworkUrl("https://i.ytimg.com/vi/dQw4w9WgXcQ/default.jpg", 1024),
        )
        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
            TrackArtworkLogic.upgradeArtworkUrl("https://i.ytimg.com/vi/dQw4w9WgXcQ/mqdefault.jpg", 400),
        )
        assertEquals(
            "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
            TrackArtworkLogic.nextYtimgFallbackUrl("https://i.ytimg.com/vi/dQw4w9WgXcQ/hq720.jpg"),
        )
        assertNull(TrackArtworkLogic.nextYtimgFallbackUrl("https://lh3.googleusercontent.com/img123=w1024-h1024"))
    }

    @Test
    fun computeSampleSize_scalesLargeDimensionsByPowersOfTwo() {
        assertEquals(1, TrackArtworkLogic.computeSampleSize(512, 512, maxDimPx = 1024))
        assertEquals(1, TrackArtworkLogic.computeSampleSize(1024, 1024, maxDimPx = 1024))
        assertEquals(2, TrackArtworkLogic.computeSampleSize(2048, 2048, maxDimPx = 1024))
        assertEquals(4, TrackArtworkLogic.computeSampleSize(4096, 2048, maxDimPx = 1024))
    }
}
