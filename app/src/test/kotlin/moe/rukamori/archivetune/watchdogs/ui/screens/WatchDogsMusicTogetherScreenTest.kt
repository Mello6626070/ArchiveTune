package moe.rukamori.archivetune.watchdogs.ui.screens

import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.viewmodels.MusicTogetherActivityLogUiModels
import moe.rukamori.archivetune.viewmodels.MusicTogetherDialogUiState
import moe.rukamori.archivetune.viewmodels.MusicTogetherHostUiModel
import moe.rukamori.archivetune.viewmodels.MusicTogetherJoinUiModel
import moe.rukamori.archivetune.viewmodels.MusicTogetherParticipantUiModel
import moe.rukamori.archivetune.viewmodels.MusicTogetherParticipantUiModels
import moe.rukamori.archivetune.viewmodels.MusicTogetherPlaybackUiModel
import moe.rukamori.archivetune.viewmodels.MusicTogetherSessionShareUiModel
import moe.rukamori.archivetune.viewmodels.MusicTogetherStatusUiModel
import moe.rukamori.archivetune.viewmodels.MusicTogetherUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchDogsMusicTogetherScreenTest {
    @Test
    fun buildTogetherBentoState_handlesIdleFallbackAndActiveHostRoom() {
        val idle = buildTogetherBentoState(
            model = null,
            fallbackTrackTitle = "Cbat",
            fallbackTrackArtist = "Hudson Mohawke",
            elapsedLabel = "01:28 / 04:03",
        )
        assertEquals("STANDBY", idle.roomCode)
        assertEquals("IDLE", idle.roleLabel)
        assertEquals("--", idle.jitterLabel)
        assertEquals("Hudson Mohawke", idle.nowSyncingArtist)
        assertEquals("Cbat", idle.nowSyncingDetail)
        assertFalse(idle.isActive)

        val activeModel = MusicTogetherUiModel(
            showWelcomeDialog = false,
            welcomeDontShowAgain = true,
            dialog = MusicTogetherDialogUiState.None,
            status = MusicTogetherStatusUiModel(
                titleResId = R.string.together_status,
                stateLabelResId = R.string.together_hosting,
                errorMessage = null,
                iconResId = R.drawable.fire,
                active = true,
                error = false,
                waitingApproval = false,
                canLeave = true,
            ),
            sessionShare = MusicTogetherSessionShareUiModel(
                labelResId = R.string.session_code,
                value = "ROOM-7419",
                maxLines = 1,
            ),
            playback = MusicTogetherPlaybackUiModel(
                title = "Cbat",
                artists = "Hudson Mohawke",
                playbackStateResId = R.string.together_hosting,
                queueSize = 12,
                currentIndexLabel = "1 / 12",
                shuffleEnabled = false,
                repeatMode = 0,
            ),
            host = MusicTogetherHostUiModel(
                onlineMode = true,
                displayName = "You",
                port = 42117,
                allowGuestsToAddTracks = true,
                allowGuestsToControlPlayback = false,
                requireHostApprovalToJoin = true,
                visible = true,
                startEnabled = false,
                loading = false,
            ),
            join = MusicTogetherJoinUiModel(
                onlineMode = true,
                input = "",
                hintResId = R.string.together_join_code_hint,
                canJoin = false,
                disabled = true,
                joined = false,
                waitingApproval = false,
                joining = false,
            ),
            participants = MusicTogetherParticipantUiModels(
                listOf(
                    MusicTogetherParticipantUiModel(
                        id = "host_1",
                        name = "You",
                        host = true,
                        pending = false,
                        connected = true,
                        showApproveActions = false,
                        showModerationActions = false,
                        showTransferHostAction = false,
                    ),
                    MusicTogetherParticipantUiModel(
                        id = "guest_1",
                        name = "Alex_M",
                        host = false,
                        pending = false,
                        connected = true,
                        showApproveActions = false,
                        showModerationActions = true,
                        showTransferHostAction = true,
                    ),
                    MusicTogetherParticipantUiModel(
                        id = "guest_2",
                        name = "Elena_K",
                        host = false,
                        pending = true,
                        connected = true,
                        showApproveActions = true,
                        showModerationActions = false,
                        showTransferHostAction = false,
                    ),
                ),
            ),
            activityLog = MusicTogetherActivityLogUiModels(emptyList()),
        )

        val activeBento = buildTogetherBentoState(
            model = activeModel,
            fallbackTrackTitle = null,
            fallbackTrackArtist = null,
            elapsedLabel = "01:28 / 04:03",
        )

        assertTrue(activeBento.isActive)
        assertEquals("ROOM-7419", activeBento.roomCode)
        assertEquals("HOST", activeBento.roleLabel)
        assertEquals("SYNCED", activeBento.roleStatus)
        assertEquals("LIVE", activeBento.jitterLabel)
        assertEquals("Hudson Mohawke", activeBento.nowSyncingArtist)
        assertEquals("Cbat • 01:28 / 04:03", activeBento.nowSyncingDetail)
        assertEquals("12", activeBento.queueCountLabel)
        assertEquals(3, activeBento.peers.size)
        assertEquals("You (Host)", activeBento.peers[0].name)
        assertTrue(activeBento.peers[0].isSelfOrHost)
        assertEquals("Alex_M", activeBento.peers[1].name)
        assertTrue(activeBento.peers[1].isConnected)
        assertEquals("Elena_K", activeBento.peers[2].name)
        assertTrue(activeBento.peers[2].isPendingApproval)

        activeBento.peers.forEach { peer ->
            assertFalse(peer.subtitle.contains("//"))
            assertFalse(peer.subtitle.contains("DedSec", ignoreCase = true))
        }
    }
}
