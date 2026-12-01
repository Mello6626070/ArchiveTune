/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.watchdogs.ui

import moe.rukamori.archivetune.ui.player.parseAodLyricsTickerData
import moe.rukamori.archivetune.ui.player.shouldAutoActivateLockscreenHud
import moe.rukamori.archivetune.ui.player.textAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchDogsLockscreenAodTest {
    @Test
    fun shouldAutoActivateLockscreenHud_activatesWhenEnabledAndLockedOrAutoStart() {
        assertTrue(
            shouldAutoActivateLockscreenHud(
                isAodEnabled = true,
                shouldAutoStart = true,
                requireAutoStart = true,
                isKeyguardLocked = true,
                hasRestorablePlayback = true,
            ),
        )
        assertTrue(
            shouldAutoActivateLockscreenHud(
                isAodEnabled = true,
                shouldAutoStart = true,
                requireAutoStart = false,
                isKeyguardLocked = true,
                hasRestorablePlayback = true,
            ),
        )
        assertFalse(
            shouldAutoActivateLockscreenHud(
                isAodEnabled = false,
                shouldAutoStart = true,
                requireAutoStart = true,
                isKeyguardLocked = true,
                hasRestorablePlayback = true,
            ),
        )
        assertFalse(
            shouldAutoActivateLockscreenHud(
                isAodEnabled = true,
                shouldAutoStart = false,
                requireAutoStart = true,
                isKeyguardLocked = true,
                hasRestorablePlayback = true,
            ),
        )
        assertFalse(
            shouldAutoActivateLockscreenHud(
                isAodEnabled = true,
                shouldAutoStart = true,
                requireAutoStart = true,
                isKeyguardLocked = true,
                hasRestorablePlayback = false,
            ),
        )
    }

    @Test
    fun parseAodLyricsTickerData_extractsSyncedLrcLinesForLockscreenRibbon() {
        val rawLrc =
            """
            [00:01.00] ctOS signal online
            [00:05.00] DedSec override active
            """.trimIndent()
        val data = parseAodLyricsTickerData(rawLrc)
        assertEquals("ctOS signal online", data.textAt(1_500L))
        assertEquals("DedSec override active", data.textAt(5_200L))
        assertNull(parseAodLyricsTickerData(null).textAt(0L))
    }
}
