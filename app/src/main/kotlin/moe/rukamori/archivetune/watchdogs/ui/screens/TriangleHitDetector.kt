package moe.rukamori.archivetune.watchdogs.ui.screens

enum class HubNodeAction {
    ALL_SONGS,
    NOW_PLAYING,
    DISCOVER_FEED,
    RECOGNIZE,
    FOLDERS,
    PLAYLISTS,
    SHUFFLE,
}

data class Triangle2D(
    val ax: Float,
    val ay: Float,
    val bx: Float,
    val by: Float,
    val cx: Float,
    val cy: Float,
) {
    val centroidX: Float get() = (ax + bx + cx) / 3f
    val centroidY: Float get() = (ay + by + cy) / 3f
}

data class HubTriangleNode(
    val action: HubNodeAction,
    val label: String,
    val subLabel: String,
    val showPlusBadge: Boolean,
    val normalized: Triangle2D,
) {
    fun scaledTo(width: Float, height: Float): Triangle2D = Triangle2D(
        ax = normalized.ax * width,
        ay = normalized.ay * height,
        bx = normalized.bx * width,
        by = normalized.by * height,
        cx = normalized.cx * width,
        cy = normalized.cy * height,
    )
}

/**
 * Barycentric point-in-triangle hit detector for the isometric hub mesh.
 */
object TriangleHitDetector {
    private const val EDGE_EPSILON = -1e-4f

    fun containsPoint(triangle: Triangle2D, px: Float, py: Float): Boolean {
        val v0x = triangle.cx - triangle.ax
        val v0y = triangle.cy - triangle.ay
        val v1x = triangle.bx - triangle.ax
        val v1y = triangle.by - triangle.ay
        val v2x = px - triangle.ax
        val v2y = py - triangle.ay

        val dot00 = v0x * v0x + v0y * v0y
        val dot01 = v0x * v1x + v0y * v1y
        val dot02 = v0x * v2x + v0y * v2y
        val dot11 = v1x * v1x + v1y * v1y
        val dot12 = v1x * v2x + v1y * v2y

        val denom = dot00 * dot11 - dot01 * dot01
        if (denom == 0f) return false
        val invDenom = 1f / denom
        val u = (dot11 * dot02 - dot01 * dot12) * invDenom
        val v = (dot00 * dot12 - dot01 * dot02) * invDenom
        val w = 1f - u - v

        return u >= EDGE_EPSILON && v >= EDGE_EPSILON && w >= EDGE_EPSILON
    }

    fun findHitNode(
        nodes: List<HubTriangleNode>,
        px: Float,
        py: Float,
        width: Float,
        height: Float,
    ): HubTriangleNode? {
        if (width <= 0f || height <= 0f) return null
        if (px < 0f || py < 0f || px > width || py > height) return null
        return nodes.firstOrNull { node ->
            containsPoint(node.scaledTo(width, height), px, py)
        }
    }

    fun defaultMeshNodes(): List<HubTriangleNode> = listOf(
        HubTriangleNode(
            action = HubNodeAction.ALL_SONGS,
            label = "All Songs",
            subLabel = "LOCAL + STREAM",
            showPlusBadge = false,
            normalized = Triangle2D(0f, 0f, 0.50f, 0f, 0f, 0.521f),
        ),
        HubTriangleNode(
            action = HubNodeAction.NOW_PLAYING,
            label = "Now Playing",
            subLabel = "ACTIVE STREAM",
            showPlusBadge = true,
            normalized = Triangle2D(0f, 0.521f, 0.50f, 0f, 0.479f, 0.460f),
        ),
        HubTriangleNode(
            action = HubNodeAction.DISCOVER_FEED,
            label = "Discover Feed",
            subLabel = "YOUTUBE FEED",
            showPlusBadge = false,
            normalized = Triangle2D(0.50f, 0f, 1f, 0f, 1f, 0.540f),
        ),
        HubTriangleNode(
            action = HubNodeAction.RECOGNIZE,
            label = "Recognize",
            subLabel = "AUDIO ID",
            showPlusBadge = true,
            normalized = Triangle2D(0.50f, 0f, 1f, 0.540f, 0.479f, 0.460f),
        ),
        HubTriangleNode(
            action = HubNodeAction.FOLDERS,
            label = "Folders",
            subLabel = "FILE SYSTEM",
            showPlusBadge = true,
            normalized = Triangle2D(0f, 0.521f, 0.479f, 0.460f, 0.521f, 1f),
        ),
        HubTriangleNode(
            action = HubNodeAction.PLAYLISTS,
            label = "Playlists",
            subLabel = "YT • SPOTIFY • M3U8",
            showPlusBadge = false,
            normalized = Triangle2D(0f, 0.521f, 0.521f, 1f, 0f, 1f),
        ),
        HubTriangleNode(
            action = HubNodeAction.SHUFFLE,
            label = "Shuffle",
            subLabel = "RANDOM PLAY",
            showPlusBadge = false,
            normalized = Triangle2D(0.479f, 0.460f, 1f, 0.540f, 1f, 1f),
        ),
        HubTriangleNode(
            action = HubNodeAction.SHUFFLE,
            label = "Shuffle",
            subLabel = "RANDOM PLAY",
            showPlusBadge = false,
            normalized = Triangle2D(0.479f, 0.460f, 1f, 1f, 0.521f, 1f),
        ),
    )
}
