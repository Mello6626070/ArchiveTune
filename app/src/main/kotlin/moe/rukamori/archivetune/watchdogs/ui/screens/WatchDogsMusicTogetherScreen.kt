package moe.rukamori.archivetune.watchdogs.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import moe.rukamori.archivetune.LocalPlayerConnection
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.viewmodels.MusicTogetherEffect
import moe.rukamori.archivetune.viewmodels.MusicTogetherScreenState
import moe.rukamori.archivetune.viewmodels.MusicTogetherUiModel
import moe.rukamori.archivetune.viewmodels.MusicTogetherViewModel
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens

data class TogetherPeerCardModel(
    val id: String,
    val name: String,
    val subtitle: String,
    val isSelfOrHost: Boolean,
    val isConnected: Boolean,
    val isPendingApproval: Boolean,
)

data class TogetherBentoState(
    val roomCode: String = "STANDBY",
    val roleLabel: String = "IDLE",
    val roleStatus: String = "READY",
    val jitterLabel: String = "--",
    val jitterStatus: String = "STANDBY",
    val nowSyncingArtist: String = "No Track Active",
    val nowSyncingDetail: String = "Start or join a room",
    val queueCountLabel: String = "OPEN",
    val isActive: Boolean = false,
    val isWaitingApproval: Boolean = false,
    val isHostRole: Boolean = false,
    val isOnlineMode: Boolean = true,
    val displayName: String = "Host",
    val allowGuestsAddTracks: Boolean = true,
    val allowGuestsControl: Boolean = false,
    val requireApproval: Boolean = false,
    val shareValue: String? = null,
    val errorMessage: String? = null,
    val peers: List<TogetherPeerCardModel> = emptyList(),
)

fun buildTogetherBentoState(
    model: MusicTogetherUiModel?,
    fallbackTrackTitle: String?,
    fallbackTrackArtist: String?,
    elapsedLabel: String?,
): TogetherBentoState {
    if (model == null) {
        return TogetherBentoState(
            nowSyncingArtist = fallbackTrackArtist ?: "No Track Active",
            nowSyncingDetail = fallbackTrackTitle ?: "Standby",
        )
    }

    val rawShare = model.sessionShare?.value?.trim()
    val roomCode = when {
        !rawShare.isNullOrBlank() && rawShare.length <= 24 -> rawShare
        !rawShare.isNullOrBlank() -> rawShare.takeLast(12).uppercase()
        model.status.active -> "ROOM LIVE"
        model.join.joining -> "JOINING..."
        model.status.waitingApproval -> "PENDING"
        else -> "STANDBY"
    }

    val peers = buildList {
        for (i in 0 until model.participants.size) {
            val p = model.participants[i]
            val roleSub = when {
                p.host -> "MASTER CLOCK • HOST"
                p.pending -> "PENDING APPROVAL • TAP"
                p.connected -> "SYNCED • CONNECTED"
                else -> "OFFLINE"
            }
            add(
                TogetherPeerCardModel(
                    id = p.id,
                    name = if (p.host) "${p.name} (Host)" else p.name,
                    subtitle = roleSub,
                    isSelfOrHost = p.host,
                    isConnected = p.connected && !p.pending,
                    isPendingApproval = p.showApproveActions,
                ),
            )
        }
    }

    val isHost = model.host.visible && (model.status.active || model.host.loading) && !model.join.joined
    val roleLabel = when {
        model.join.joined -> "GUEST"
        isHost -> "HOST"
        else -> "IDLE"
    }
    val roleStatus = when {
        model.status.active -> "SYNCED"
        model.status.waitingApproval -> "WAIT"
        model.host.loading -> "INIT"
        else -> "READY"
    }

    val syncArtist = model.playback.artists?.takeIf { it.isNotBlank() }
        ?: fallbackTrackArtist?.takeIf { it.isNotBlank() }
        ?: "Standby"
    val syncTitle = model.playback.title?.takeIf { it.isNotBlank() }
        ?: fallbackTrackTitle?.takeIf { it.isNotBlank() }
        ?: "Select Track"
    val syncDetail = if (!elapsedLabel.isNullOrBlank()) "$syncTitle • $elapsedLabel" else syncTitle

    return TogetherBentoState(
        roomCode = roomCode,
        roleLabel = roleLabel,
        roleStatus = roleStatus,
        jitterLabel = if (model.status.active) "LIVE" else "--",
        jitterStatus = if (model.status.active) "SYNCED" else "STANDBY",
        nowSyncingArtist = syncArtist,
        nowSyncingDetail = syncDetail,
        queueCountLabel = if (model.playback.queueSize > 0) "${model.playback.queueSize}" else "OPEN",
        isActive = model.status.active,
        isWaitingApproval = model.status.waitingApproval,
        isHostRole = isHost || !model.join.joined,
        isOnlineMode = model.host.onlineMode,
        displayName = model.host.displayName,
        allowGuestsAddTracks = model.host.allowGuestsToAddTracks,
        allowGuestsControl = model.host.allowGuestsToControlPlayback,
        requireApproval = model.host.requireHostApprovalToJoin,
        shareValue = rawShare,
        errorMessage = model.status.errorMessage,
        peers = peers,
    )
}

@Composable
fun WatchDogsMusicTogetherScreen(
    fallbackTrackTitle: String?,
    fallbackTrackArtist: String?,
    elapsedLabel: String?,
    onBack: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MusicTogetherViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val playerConnection = LocalPlayerConnection.current
    val screenState by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(playerConnection?.service) {
        viewModel.attachService(playerConnection?.service)
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is MusicTogetherEffect.CopyText -> {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(
                        ClipData.newPlainText(context.getString(effect.labelResId), effect.value),
                    )
                }

                is MusicTogetherEffect.ShareText -> {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, effect.value)
                    }
                    context.startActivity(Intent.createChooser(share, null))
                }

                is MusicTogetherEffect.ToastMessage -> {
                    Toast.makeText(context, effect.messageResId, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val model = (screenState as? MusicTogetherScreenState.Success)?.model
    val bento = remember(model, fallbackTrackTitle, fallbackTrackArtist, elapsedLabel) {
        buildTogetherBentoState(model, fallbackTrackTitle, fallbackTrackArtist, elapsedLabel)
    }

    var isJoinInputVisible by rememberSaveable { mutableStateOf(false) }
    var joinInputDraft by rememberSaveable { mutableStateOf("") }
    var isNameEditVisible by rememberSaveable { mutableStateOf(false) }
    var nameDraft by rememberSaveable { mutableStateOf("") }
    var showPermissionsStrip by rememberSaveable { mutableStateOf(false) }

    val peerRows = remember(bento.peers) { bento.peers.chunked(2) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WatchDogsTokens.SlateCanvas)
            .testTag("watchdogs_together_screen"),
    ) {
        // Header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 44.dp)
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.BorderStroke)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "MUSIC TOGETHER",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = WatchDogsTokens.DedSecMint,
                )
                Box(
                    modifier = Modifier
                        .background(WatchDogsTokens.PanelElevatedFill)
                        .border(1.dp, WatchDogsTokens.CtOsCyan)
                        .clickable {
                            val next = !bento.isOnlineMode
                            viewModel.setHostModeOnline(next)
                            viewModel.setJoinModeOnline(next)
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (bento.isOnlineMode) "ONLINE" else "LAN",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
                    .background(WatchDogsTokens.PanelElevatedFill)
                    .border(1.dp, WatchDogsTokens.BorderStroke)
                    .testTag("together_back_button")
                    .clickable(onClick = onBack)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "BACK",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.CtOsCyan,
                )
            }
        }

        // Scrollable 4-col Bento + Peer Grid
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!bento.errorMessage.isNullOrBlank()) {
                item(key = "together_error") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.SignalOrange)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = bento.errorMessage,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = WatchDogsTokens.SignalOrange,
                        )
                    }
                }
            }

            // Row 1: Active Room (2 cols) + Role (1 col) + Jitter (1 col)
            item(key = "together_row_1") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(2f)
                            .height(72.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(
                                width = 2.dp,
                                color = if (bento.isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.BorderStroke,
                            )
                            .clickable(enabled = !bento.shareValue.isNullOrBlank()) {
                                bento.shareValue?.let { value ->
                                    viewModel.copySessionValue(R.string.session_code, value)
                                }
                            }
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "ACTIVE ROOM",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                color = if (bento.isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.OnSurfaceMuted,
                            )
                            Text(
                                text = if (!bento.shareValue.isNullOrBlank()) "COPY" else "NAME",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                color = WatchDogsTokens.OnSurfaceMuted,
                                modifier = Modifier.clickable {
                                    if (!bento.shareValue.isNullOrBlank()) {
                                        viewModel.copySessionValue(R.string.session_code, bento.shareValue)
                                    } else {
                                        nameDraft = bento.displayName
                                        isNameEditVisible = !isNameEditVisible
                                    }
                                },
                            )
                        }
                        Text(
                            text = bento.roomCode,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            letterSpacing = 0.8.sp,
                            color = WatchDogsTokens.HudWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .background(WatchDogsTokens.PanelElevatedFill)
                            .border(1.dp, WatchDogsTokens.CtOsCyan.copy(alpha = 0.6f))
                            .clickable { showPermissionsStrip = !showPermissionsStrip }
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "ROLE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.CtOsCyan,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = bento.roleLabel,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = WatchDogsTokens.HudWhite,
                        )
                        Text(
                            text = bento.roleStatus,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.DedSecMint,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "JITTER",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.OnSurfaceMuted,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = bento.jitterLabel,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = if (bento.isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.OnSurfaceMuted,
                        )
                        Text(
                            text = bento.jitterStatus,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = if (bento.isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.OnSurfaceMuted,
                        )
                    }
                }
            }

            // Row 2: Now Syncing (2 cols) + Invite (1 col) + Queue (1 col)
            item(key = "together_row_2") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(2f)
                            .height(68.dp)
                            .background(WatchDogsTokens.PanelElevatedFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "NOW SYNCING",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.CtOsCyan,
                        )
                        Column {
                            Text(
                                text = bento.nowSyncingArtist,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                color = WatchDogsTokens.HudWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = bento.nowSyncingDetail,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                color = WatchDogsTokens.OnSurfaceMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.CtOsCyan)
                            .clickable {
                                val shareVal = bento.shareValue
                                if (!shareVal.isNullOrBlank()) {
                                    viewModel.shareSessionValue(shareVal)
                                } else {
                                    viewModel.startSession()
                                }
                            }
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "INVITE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.CtOsCyan,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "+",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = WatchDogsTokens.CtOsCyan,
                        )
                        Text(
                            text = "SHARE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.HudWhite,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .clickable(onClick = onOpenQueue)
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "QUEUE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.OnSurfaceMuted,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = bento.queueCountLabel,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = WatchDogsTokens.HudWhite,
                        )
                        Text(
                            text = "PEERS",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.OnSurfaceMuted,
                        )
                    }
                }
            }

            if (isJoinInputVisible) {
                item(key = "together_join_inline") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.CtOsCyan)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (joinInputDraft.isEmpty()) {
                                Text(
                                    text = if (bento.isOnlineMode) "Enter 6-char Room Code..." else "Paste LAN join link...",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = WatchDogsTokens.OnSurfaceMuted,
                                )
                            }
                            BasicTextField(
                                value = joinInputDraft,
                                onValueChange = { joinInputDraft = it },
                                singleLine = true,
                                cursorBrush = SolidColor(WatchDogsTokens.CtOsCyan),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (joinInputDraft.isNotBlank()) {
                                            viewModel.setJoinModeOnline(bento.isOnlineMode)
                                            viewModel.submitJoinInput(joinInputDraft)
                                            isJoinInputVisible = false
                                        }
                                    },
                                ),
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = WatchDogsTokens.HudWhite,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 56.dp, minHeight = 36.dp)
                                .background(WatchDogsTokens.CtOsCyan)
                                .clickable {
                                    if (joinInputDraft.isNotBlank()) {
                                        viewModel.setJoinModeOnline(bento.isOnlineMode)
                                        viewModel.submitJoinInput(joinInputDraft)
                                        isJoinInputVisible = false
                                    }
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "CONNECT",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                color = WatchDogsTokens.DarkInk,
                            )
                        }
                    }
                }
            }

            if (isNameEditVisible) {
                item(key = "together_name_inline") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.DedSecMint)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            BasicTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it },
                                singleLine = true,
                                cursorBrush = SolidColor(WatchDogsTokens.DedSecMint),
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = WatchDogsTokens.HudWhite,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 56.dp, minHeight = 36.dp)
                                .background(WatchDogsTokens.DedSecMint)
                                .clickable {
                                    viewModel.submitDisplayName(nameDraft)
                                    isNameEditVisible = false
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "SAVE",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                color = WatchDogsTokens.DarkInk,
                            )
                        }
                    }
                }
            }

            if (showPermissionsStrip && bento.isHostRole) {
                item(key = "together_host_perms") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TogetherToggleChip(
                            label = "GUEST QUEUE",
                            enabled = bento.allowGuestsAddTracks,
                            onClick = { viewModel.setAllowGuestsToAddTracks(!bento.allowGuestsAddTracks) },
                            modifier = Modifier.weight(1f),
                        )
                        TogetherToggleChip(
                            label = "CONTROL",
                            enabled = bento.allowGuestsControl,
                            onClick = { viewModel.setAllowGuestsToControlPlayback(!bento.allowGuestsControl) },
                            modifier = Modifier.weight(1f),
                        )
                        TogetherToggleChip(
                            label = "APPROVAL",
                            enabled = bento.requireApproval,
                            onClick = { viewModel.setRequireHostApprovalToJoin(!bento.requireApproval) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Connected Peers 2-column grid + dashed + JOIN SESSION card
            items(peerRows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pair.forEach { peer ->
                        TogetherPeerCard(
                            peer = peer,
                            onClick = {
                                if (peer.isPendingApproval) {
                                    viewModel.approveParticipant(peer.id)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        TogetherJoinSessionDashedCard(
                            onClick = { isJoinInputVisible = !isJoinInputVisible },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (bento.peers.size % 2 == 0) {
                item(key = "together_join_row_standalone") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (bento.peers.isEmpty()) {
                            TogetherPeerCard(
                                peer = TogetherPeerCardModel(
                                    id = "self_local",
                                    name = "${bento.displayName} (You)",
                                    subtitle = if (bento.isActive) "CONNECTED" else "STANDBY • TAP RENAME",
                                    isSelfOrHost = true,
                                    isConnected = bento.isActive,
                                    isPendingApproval = false,
                                ),
                                onClick = {
                                    nameDraft = bento.displayName
                                    isNameEditVisible = !isNameEditVisible
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        TogetherJoinSessionDashedCard(
                            onClick = { isJoinInputVisible = !isJoinInputVisible },
                            modifier = Modifier.weight(1f),
                        )
                        if (bento.peers.isNotEmpty()) {
                            Box(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Action Keycaps row
            item(key = "together_action_keycaps") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("together_action_keycaps"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .testTag("together_new_room_button")
                            .clickable { viewModel.startSession() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "NEW ROOM",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = WatchDogsTokens.CtOsCyan,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .testTag("together_join_code_button")
                            .clickable { isJoinInputVisible = !isJoinInputVisible },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "JOIN CODE",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = WatchDogsTokens.HudWhite,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.SignalOrange)
                            .testTag("together_disconnect_button")
                            .clickable { viewModel.leaveSession() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "DISCONNECT",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = WatchDogsTokens.SignalOrange,
                        )
                    }
                }
            }
        }

        // Bottom Status Footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.BorderStroke)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SYNC ENGINE",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
            )
            Text(
                text = if (bento.isActive) "ROOM ACTIVE" else "READY TO SYNC",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = if (bento.isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.CtOsCyan,
            )
        }
    }
}

@Composable
private fun TogetherPeerCard(
    peer: TogetherPeerCardModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (peer.isSelfOrHost) WatchDogsTokens.HudWhite else WatchDogsTokens.PanelFill
    val borderColor = if (peer.isSelfOrHost) WatchDogsTokens.HudWhite else WatchDogsTokens.BorderStroke
    val nameColor = if (peer.isSelfOrHost) WatchDogsTokens.DarkInk else WatchDogsTokens.HudWhite
    val subColor = when {
        peer.isSelfOrHost -> WatchDogsTokens.MutedLightText
        peer.isPendingApproval -> WatchDogsTokens.SignalOrange
        peer.isConnected -> WatchDogsTokens.DedSecMint
        else -> WatchDogsTokens.OnSurfaceMuted
    }
    val dotColor = when {
        peer.isPendingApproval -> WatchDogsTokens.SignalOrange
        peer.isConnected -> WatchDogsTokens.DedSecMint
        else -> WatchDogsTokens.OnSurfaceMuted
    }

    Column(
        modifier = modifier
            .height(58.dp)
            .background(bgColor)
            .border(1.dp, borderColor)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = peer.name,
                fontFamily = InterFontFamily,
                fontWeight = if (peer.isSelfOrHost) FontWeight.Black else FontWeight.Bold,
                fontSize = 11.sp,
                color = nameColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        Text(
            text = peer.subtitle,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            color = subColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TogetherJoinSessionDashedCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cyanColor = WatchDogsTokens.CtOsCyan.copy(alpha = 0.6f)
    Box(
        modifier = modifier
            .height(58.dp)
            .background(WatchDogsTokens.PanelElevatedFill)
            .clickable(onClick = onClick),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                color = cyanColor,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                ),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "+ JOIN SESSION",
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                color = WatchDogsTokens.CtOsCyan,
            )
            Text(
                text = "Enter Room Code",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                color = WatchDogsTokens.HudWhite,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TogetherToggleChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 36.dp)
            .background(if (enabled) WatchDogsTokens.DedSecMint else WatchDogsTokens.PanelElevatedFill)
            .border(1.dp, if (enabled) WatchDogsTokens.DedSecMint else WatchDogsTokens.BorderStroke)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            color = if (enabled) WatchDogsTokens.DarkInk else WatchDogsTokens.OnSurfaceMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
