package moe.rukamori.archivetune.watchdogs.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TriangleHitTest {
    @Test
    fun containsPoint_detectsInteriorAndRejectsExterior() {
        val tri = Triangle2D(
            ax = 0f,
            ay = 0f,
            bx = 100f,
            by = 0f,
            cx = 0f,
            cy = 100f,
        )
        assertTrue(TriangleHitDetector.containsPoint(tri, px = 20f, py = 20f))
        assertFalse(TriangleHitDetector.containsPoint(tri, px = 80f, py = 80f))
        assertFalse(TriangleHitDetector.containsPoint(tri, px = -1f, py = 10f))
    }

    @Test
    fun findHitNode_coversFullMeshWithoutDeadZonesIncludingSharedDiagonal() {
        val width = 1000f
        val height = 1000f
        val nodes = TriangleHitDetector.defaultMeshNodes()

        assertEquals(
            setOf(
                HubNodeAction.ALL_SONGS,
                HubNodeAction.NOW_PLAYING,
                HubNodeAction.DISCOVER_FEED,
                HubNodeAction.RECOGNIZE,
                HubNodeAction.FOLDERS,
                HubNodeAction.PLAYLISTS,
                HubNodeAction.SHUFFLE,
            ),
            HubNodeAction.entries.toSet(),
        )

        nodes.forEach { node ->
            assertFalse("Unexpected slashes in label: ${node.label}", node.label.contains("//"))
            assertFalse("Unexpected slashes in subLabel: ${node.subLabel}", node.subLabel.contains("//"))
            assertFalse("Unexpected game lore in subLabel: ${node.subLabel}", node.subLabel.contains("SCOUT", ignoreCase = true))
            assertFalse("Unexpected game lore in subLabel: ${node.subLabel}", node.subLabel.contains("SNEAK", ignoreCase = true))
        }

        assertEquals(HubNodeAction.ALL_SONGS, TriangleHitDetector.findHitNode(nodes, px = 100f, py = 100f, width = width, height = height)?.action)
        assertEquals(HubNodeAction.NOW_PLAYING, TriangleHitDetector.findHitNode(nodes, px = 380f, py = 360f, width = width, height = height)?.action)
        assertEquals(HubNodeAction.DISCOVER_FEED, TriangleHitDetector.findHitNode(nodes, px = 850f, py = 120f, width = width, height = height)?.action)
        assertEquals(HubNodeAction.RECOGNIZE, TriangleHitDetector.findHitNode(nodes, px = 680f, py = 350f, width = width, height = height)?.action)
        assertEquals(HubNodeAction.FOLDERS, TriangleHitDetector.findHitNode(nodes, px = 250f, py = 700f, width = width, height = height)?.action)
        assertEquals(HubNodeAction.PLAYLISTS, TriangleHitDetector.findHitNode(nodes, px = 120f, py = 880f, width = width, height = height)?.action)
        assertEquals(HubNodeAction.SHUFFLE, TriangleHitDetector.findHitNode(nodes, px = 780f, py = 780f, width = width, height = height)?.action)

        // Shared diagonal midpoint between All Songs and Now Playing: (250, 260)
        val edgeHit = TriangleHitDetector.findHitNode(nodes, px = 250f, py = 260f, width = width, height = height)
        assertNotNull(edgeHit)

        for (ix in 1..19) {
            for (iy in 1..19) {
                val px = ix * 50f
                val py = iy * 50f
                val hit = TriangleHitDetector.findHitNode(nodes, px = px, py = py, width = width, height = height)
                assertNotNull("Expected hit at ($px, $py)", hit)
            }
        }

        assertNull(TriangleHitDetector.findHitNode(nodes, px = -10f, py = 500f, width = width, height = height))
        assertNull(TriangleHitDetector.findHitNode(nodes, px = 1010f, py = 500f, width = width, height = height))
    }

    @Test
    fun hubNowPlayingCard_hasExpandedHeightAndCorrectStatusLabels() {
        assertTrue(
            "Expected expanded Hub Now Playing height > 96dp, got $HUB_NOW_PLAYING_MIN_HEIGHT_DP",
            HUB_NOW_PLAYING_MIN_HEIGHT_DP >= 140,
        )
        assertEquals("STANDBY", resolveHubNowPlayingStatus(hasTrack = false, isPlaying = false))
        assertEquals("STANDBY", resolveHubNowPlayingStatus(hasTrack = false, isPlaying = true))
        assertEquals("NOW PLAYING", resolveHubNowPlayingStatus(hasTrack = true, isPlaying = true))
        assertEquals("PAUSED", resolveHubNowPlayingStatus(hasTrack = true, isPlaying = false))
    }
}
