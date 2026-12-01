package moe.rukamori.archivetune.watchdogs.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchDogsSettingsScreenTest {
    @Test
    fun buildSettingsSummaryMetrics_mapsPreferencesAndCountsCleanly() {
        val synced = buildSettingsSummaryMetrics(
            accountName = "Rukamori",
            hasInnerTubeCookie = true,
            hasSpotifyAccount = false,
            audioQualityRaw = "HIGH",
            crossfadeEnabled = true,
            crossfadeDurationSec = 4.5f,
            togetherActive = true,
            togetherPeerCount = 3,
            lrclibEnabled = true,
            betterLyricsEnabled = true,
            discordRpcEnabled = true,
            hasDiscordToken = true,
            contentCountry = "JP",
            maxSongCacheMb = 1433,
            localTrackCount = 145,
            versionName = "3.8.0",
            leakCanaryEnabled = true,
        )

        assertEquals("Rukamori", synced.accountName)
        assertEquals("SYNCED", synced.accountBadge)
        assertEquals("HIGH HQ", synced.audioQualityLabel)
        assertEquals("4.5s", synced.fadeValueLabel)
        assertTrue(synced.fadeEnabled)
        assertEquals("3 PEERS LIVE", synced.togetherPeerStatus)
        assertEquals("LRCLIB+", synced.lyricsProviderLabel)
        assertEquals("LINKED", synced.discordStatusLabel)
        assertTrue(synced.discordLinked)
        assertEquals("JP", synced.contentRegionLabel)
        assertEquals("1.4 GB", synced.storageCacheLabel)
        assertEquals("145 SCAN", synced.localScanLabel)
        assertEquals("v3.8.0", synced.versionBadge)
        assertTrue(synced.leakCanaryEnabled)

        val idle = buildSettingsSummaryMetrics(
            accountName = null,
            hasInnerTubeCookie = false,
            hasSpotifyAccount = false,
            audioQualityRaw = null,
            crossfadeEnabled = false,
            crossfadeDurationSec = 4.5f,
            togetherActive = false,
            togetherPeerCount = 0,
            lrclibEnabled = false,
            betterLyricsEnabled = false,
            discordRpcEnabled = false,
            hasDiscordToken = false,
            contentCountry = "SYSTEM",
            maxSongCacheMb = 512,
            localTrackCount = 0,
            versionName = "3.8.0",
        )

        assertEquals("Roci Music User", idle.accountName)
        assertEquals("LOCAL", idle.accountBadge)
        assertEquals("32-BIT HQ", idle.audioQualityLabel)
        assertEquals("OFF", idle.fadeValueLabel)
        assertFalse(idle.fadeEnabled)
        assertEquals("SYNC READY", idle.togetherPeerStatus)
        assertEquals("BUILTIN", idle.lyricsProviderLabel)
        assertEquals("OFF", idle.discordStatusLabel)
        assertEquals("GLOBAL", idle.contentRegionLabel)
        assertEquals("512 MB", idle.storageCacheLabel)
        assertFalse(idle.leakCanaryEnabled)
    }

    @Test
    fun settingsDirectoryModules_containDistinctRoutesWithoutLoreOrSlashes() {
        val routes = WatchDogsSettingsDirectoryModules.map { it.route }
        assertEquals(routes.size, routes.distinct().size)
        assertTrue(routes.size >= 24)
        assertFalse("settings/update" in routes)
        assertFalse("settings/changelog" in routes)
        assertFalse("settings/appearance/icon" in routes)
        assertTrue("settings/account" in routes)
        assertTrue("settings/appearance" in routes)
        assertTrue("settings/player" in routes)
        assertTrue("settings/lyrics" in routes)
        assertTrue("settings/discord" in routes)
        assertTrue("settings/content" in routes)
        assertTrue("settings/storage" in routes)
        assertTrue("settings/backup_restore" in routes)
        assertTrue("settings/logcat" in routes)
        assertTrue("settings/about" in routes)

        WatchDogsSettingsDirectoryModules.forEach { mod ->
            assertFalse(mod.title.contains("//"))
            assertFalse(mod.tag.contains("//"))
            assertFalse(mod.title.contains("DedSec", ignoreCase = true))
            assertFalse(mod.title.contains("ctOS", ignoreCase = true))
        }
    }
}
