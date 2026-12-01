/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.player

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.constants.AodUnlockMethod
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens

@Composable
fun AodSlideToLockButton(
    @Suppress("UNUSED_PARAMETER") accentColor: Color,
    onLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var slideOffsetPx by remember { mutableFloatStateOf(0f) }
    val maxSlidePx = 360f

    val animatedSlideOffset by animateFloatAsState(
        targetValue = slideOffsetPx,
        animationSpec = tween(durationMillis = if (slideOffsetPx == 0f) 200 else 0),
        label = "lockSlideOffset",
    )

    Box(
        modifier = modifier
            .width(260.dp)
            .height(48.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (slideOffsetPx >= maxSlidePx * 0.70f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLock()
                        }
                        slideOffsetPx = 0f
                    },
                    onDragCancel = { slideOffsetPx = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        slideOffsetPx = (slideOffsetPx + dragAmount).coerceIn(0f, maxSlidePx)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = stringResource(R.string.aod_slide_to_lock).uppercase(),
            fontFamily = BarlowCondensedFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 1.sp,
            color = WatchDogsTokens.OnSurfaceMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(animatedSlideOffset.roundToInt(), 0) }
                .padding(3.dp)
                .size(42.dp)
                .background(WatchDogsTokens.CtOsCyan),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = WatchDogsTokens.CtOsCyanInk,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun AodTouchLockOverlay(
    isLocked: Boolean,
    unlockMethod: AodUnlockMethod,
    @Suppress("UNUSED_PARAMETER") accentColor: Color,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isLocked) return

    val haptic = LocalHapticFeedback.current
    var slideOffsetPx by remember { mutableFloatStateOf(0f) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }

    val animatedSlideOffset by animateFloatAsState(
        targetValue = slideOffsetPx,
        animationSpec = if (slideOffsetPx == 0f) {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        } else {
            snap()
        },
        label = "slideOffset",
    )

    LaunchedEffect(isHolding) {
        if (isHolding) {
            val startTime = System.currentTimeMillis()
            val holdDurationMs = 1500L
            while (isHolding && holdProgress < 1f) {
                val elapsed = System.currentTimeMillis() - startTime
                holdProgress = (elapsed.toFloat() / holdDurationMs).coerceIn(0f, 1f)
                if (holdProgress >= 1f) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onUnlock()
                    break
                }
                delay(16L)
            }
        } else {
            holdProgress = 0f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WatchDogsTokens.TelemetryFill.copy(alpha = 0.88f))
            .pointerInput(Unit) {
                detectTapGestures { }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {},
                    onHorizontalDrag = { _, _ -> },
                    onDragEnd = {},
                )
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = {},
                    onVerticalDrag = { _, _ -> },
                    onDragEnd = {},
                )
            },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 56.dp)
                .fillMaxWidth()
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.CtOsCyan)
                .padding(16.dp),
        ) {
            Text(
                text = "[ TERMINAL INPUT LOCKED ]",
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                letterSpacing = 1.2.sp,
                color = WatchDogsTokens.SignalOrange,
            )
            Spacer(modifier = Modifier.height(12.dp))

            when (unlockMethod) {
                AodUnlockMethod.SLIDE -> {
                    val maxSlidePx = 360f
                    Box(
                        modifier = Modifier
                            .width(260.dp)
                            .height(52.dp)
                            .background(WatchDogsTokens.PanelElevatedFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (slideOffsetPx >= maxSlidePx * 0.70f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onUnlock()
                                        }
                                        slideOffsetPx = 0f
                                    },
                                    onDragCancel = { slideOffsetPx = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        slideOffsetPx = (slideOffsetPx + dragAmount).coerceIn(0f, maxSlidePx)
                                    }
                                )
                            },
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = stringResource(R.string.aod_slide_to_unlock).uppercase(),
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.sp,
                            color = WatchDogsTokens.HudWhite,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(animatedSlideOffset.roundToInt(), 0) }
                                .padding(4.dp)
                                .size(44.dp)
                                .background(WatchDogsTokens.CtOsCyan),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = WatchDogsTokens.CtOsCyanInk,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                AodUnlockMethod.HOLD -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .width(220.dp)
                                .height(52.dp)
                                .background(WatchDogsTokens.PanelElevatedFill)
                                .border(1.dp, WatchDogsTokens.CtOsCyan)
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            isHolding = true
                                            tryAwaitRelease()
                                            isHolding = false
                                        }
                                    )
                                }
                                .padding(horizontal = 14.dp),
                        ) {
                            Icon(
                                imageVector = if (holdProgress >= 1f) Icons.Default.LockOpen else Icons.Default.Lock,
                                contentDescription = null,
                                tint = WatchDogsTokens.CtOsCyan,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.aod_hold_to_unlock).uppercase(),
                                fontFamily = BarlowCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 1.sp,
                                color = WatchDogsTokens.HudWhite,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(220.dp)
                                .height(4.dp)
                                .background(WatchDogsTokens.PanelElevatedFill),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(holdProgress)
                                    .background(WatchDogsTokens.CtOsCyan),
                            )
                        }
                    }
                }
            }
        }
    }
}
