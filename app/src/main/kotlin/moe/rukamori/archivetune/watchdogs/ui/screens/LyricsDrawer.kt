package moe.rukamori.archivetune.watchdogs.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import moe.rukamori.archivetune.watchdogs.data.LyricLine
import moe.rukamori.archivetune.watchdogs.data.LyricWord
import moe.rukamori.archivetune.watchdogs.data.TrackEntity
import moe.rukamori.archivetune.watchdogs.ui.components.TrackCoverImage
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val MANUAL_SCROLL_TIMEOUT_MS = 3000L

fun computeLyricBlurRadiusDp(
    index: Int,
    activeIndex: Int,
): Float {
    val distance = abs(index - activeIndex)
    return when {
        distance == 0 -> 0f
        distance == 1 -> 4f
        else -> 6f
    }
}

fun computeLyricAlpha(
    index: Int,
    activeIndex: Int,
): Float {
    val distance = abs(index - activeIndex)
    return when {
        distance == 0 -> 1f
        distance == 1 -> 0.35f
        else -> 0.22f
    }
}

fun computeSyllableProgress(
    positionMs: Long,
    startMs: Long,
    endMs: Long,
): Float {
    val duration = (endMs - startMs).coerceAtLeast(1L)
    return when {
        positionMs >= endMs -> 1f
        positionMs <= startMs -> 0f
        else -> ((positionMs - startMs).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }
}

private fun isRtlText(text: String): Boolean {
    for (ch in text) {
        when (Character.getDirectionality(ch)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE,
            -> return true

            Character.DIRECTIONALITY_LEFT_TO_RIGHT,
            Character.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING,
            Character.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE,
            -> return false
        }
    }
    return false
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LyricsDrawer(
    lines: List<LyricLine>,
    activeIndex: Int,
    onSeekToTimestamp: (Long) -> Unit,
    currentTrack: TrackEntity? = null,
    providerLabel: String = "LRCLIB + BETTERLYRICS",
    onClose: () -> Unit = {},
    onOpenOptions: () -> Unit = {},
    positionProvider: () -> Long = { lines.getOrNull(activeIndex)?.timestampMs ?: 0L },
    hasTranslations: Boolean = lines.any { !it.translation.isNullOrBlank() },
    showTranslations: Boolean = true,
    isTranslating: Boolean = false,
    translationError: String? = null,
    onDismissTranslationError: () -> Unit = {},
    onTranslateClick: () -> Unit = {},
    onTranslateLongClick: () -> Unit = onOpenOptions,
    bounceFactor: Float = 1f,
    glowFactor: Float = 1f,
    fillTransitionWidthDp: Float = 8f,
    lineBlurEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val hasWordSync = remember(lines) { lines.any { it.words.isNotEmpty() } }
    val hasSyncedLines = remember(lines) { lines.any { it.isSynced } }
    val isTranslateHighlighted = isTranslating || (hasTranslations && showTranslations)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WatchDogsTokens.TelemetryFill.copy(alpha = 0.96f))
            .padding(12.dp),
    ) {
        // Sticky Top Track Header with Cyan Underline
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        WatchDogsTokens.PanelElevatedFill,
                                        WatchDogsTokens.SlateCanvas,
                                    ),
                                ),
                            )
                            .border(1.dp, WatchDogsTokens.BorderStroke),
                    ) {
                        if (currentTrack != null) {
                            TrackCoverImage(
                                track = currentTrack,
                                contentDescription = currentTrack.title,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = currentTrack?.title ?: "No Track Selected",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = WatchDogsTokens.HudWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = currentTrack?.artist ?: "Unknown Artist",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            color = WatchDogsTokens.OnSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("lyrics_close_button")
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.CtOsCyan.copy(alpha = 0.7f))
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "✕",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = WatchDogsTokens.CtOsCyan,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("lyrics_options_button")
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.CtOsCyan.copy(alpha = 0.4f))
                            .clickable(onClick = onOpenOptions),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "···",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = WatchDogsTokens.OnSurfaceMuted,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(WatchDogsTokens.CtOsCyan),
            )
        }

        // Provider / Synced / Translate Pill Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = providerLabel,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .background(WatchDogsTokens.PanelFill)
                        .border(1.dp, WatchDogsTokens.CtOsCyan.copy(alpha = 0.5f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = when {
                            lines.isEmpty() -> "TEXT"
                            hasWordSync -> "WORD SYNC"
                            hasSyncedLines -> "SYNCED"
                            else -> "PLAIN"
                        },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 20.dp)
                        .testTag("lyrics_translate_pill")
                        .background(WatchDogsTokens.PanelFill)
                        .border(
                            1.dp,
                            when {
                                isTranslateHighlighted -> WatchDogsTokens.CtOsCyan
                                hasTranslations -> WatchDogsTokens.CtOsCyan.copy(alpha = 0.45f)
                                else -> WatchDogsTokens.BorderStroke
                            },
                        )
                        .combinedClickable(
                            enabled = lines.isNotEmpty() && !isTranslating,
                            onClick = onTranslateClick,
                            onLongClick = onTranslateLongClick,
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isTranslating) "TRANSLATING..." else "TRANSLATE",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = when {
                            isTranslateHighlighted -> WatchDogsTokens.CtOsCyan
                            hasTranslations -> WatchDogsTokens.HudWhite
                            else -> WatchDogsTokens.OnSurfaceMuted
                        },
                    )
                }
            }
        }

        if (!translationError.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(WatchDogsTokens.SignalOrange)
                    .clickable(onClick = onDismissTranslationError)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = translationError,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.HudWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "✕",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = WatchDogsTokens.HudWhite,
                )
            }
        }

        if (lines.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "NO LYRICS STREAM DETECTED FOR THIS TRACK",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = WatchDogsTokens.OnSurfaceMuted,
                )
            }
        } else {
            val listState = rememberLazyListState()
            val scope = rememberCoroutineScope()
            var isManualScrolling by remember { mutableStateOf(false) }
            var lastManualScrollTime by remember { mutableLongStateOf(0L) }

            val nestedScrollConnection = remember {
                object : NestedScrollConnection {
                    override fun onPreScroll(
                        available: Offset,
                        source: NestedScrollSource,
                    ): Offset {
                        if (source == NestedScrollSource.UserInput) {
                            isManualScrolling = true
                            lastManualScrollTime = System.currentTimeMillis()
                        }
                        return Offset.Zero
                    }
                }
            }

            LaunchedEffect(isManualScrolling, lastManualScrollTime) {
                if (isManualScrolling) {
                    delay(MANUAL_SCROLL_TIMEOUT_MS)
                    isManualScrolling = false
                }
            }

            LaunchedEffect(activeIndex, isManualScrolling) {
                if (!isManualScrolling && activeIndex in lines.indices) {
                    listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(nestedScrollConnection),
                ) {
                    itemsIndexed(lines) { idx, line ->
                        val isActive = hasSyncedLines && idx == activeIndex
                        val isPast = hasSyncedLines && activeIndex >= 0 && idx < activeIndex
                        val blurRadius =
                            if (lineBlurEnabled && hasSyncedLines && activeIndex >= 0 && !isManualScrolling) {
                                computeLyricBlurRadiusDp(idx, activeIndex)
                            } else {
                                0f
                            }
                        val lineAlpha =
                            when {
                                !hasSyncedLines -> 0.90f
                                isManualScrolling -> if (isActive) 1f else 0.65f
                                activeIndex < 0 -> if (idx == 0) 0.72f else 0.38f
                                else -> computeLyricAlpha(idx, activeIndex)
                            }
                        val lineModifier = Modifier
                            .fillMaxWidth()
                            .then(if (isActive) Modifier.testTag("lyric_line_active") else Modifier)
                            .then(
                                if (line.isSynced && line.timestampMs >= 0L) {
                                    Modifier.clickable { onSeekToTimestamp(line.timestampMs) }
                                } else {
                                    Modifier
                                },
                            )
                            .then(if (blurRadius > 0f) Modifier.blur(blurRadius.dp) else Modifier)
                            .alpha(lineAlpha)

                        val textAlign = when (line.agent?.lowercase()) {
                            "v2" -> TextAlign.End
                            "v0" -> TextAlign.Center
                            else -> TextAlign.Start
                        }
                        val horizontalAlignment = when (line.agent?.lowercase()) {
                            "v2" -> Alignment.End
                            "v0" -> Alignment.CenterHorizontally
                            else -> Alignment.Start
                        }
                        val baseLayoutDirection = LocalLayoutDirection.current
                        val lineIsRtl = remember(line.text) { isRtlText(line.text) }
                        val lineLayoutDirection = remember(lineIsRtl, baseLayoutDirection) {
                            if (lineIsRtl) LayoutDirection.Rtl else baseLayoutDirection
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides lineLayoutDirection) {
                            Column(
                                modifier = lineModifier,
                                horizontalAlignment = horizontalAlignment,
                            ) {
                                if (line.isInstrumental && hasSyncedLines) {
                                    WatchDogsInstrumentalLine(
                                        startMs = line.timestampMs,
                                        endMs = line.endTimestampMs,
                                        isActive = isActive,
                                        positionProvider = positionProvider,
                                    )
                                    return@CompositionLocalProvider
                                }

                                if (!line.romanization.isNullOrBlank()) {
                                    Text(
                                        text = line.romanization,
                                        fontFamily = InterFontFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        color = if (isActive) {
                                            WatchDogsTokens.CtOsCyan.copy(alpha = 0.85f)
                                        } else {
                                            WatchDogsTokens.OnSurfaceMuted
                                        },
                                        textAlign = textAlign,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 2.dp),
                                    )
                                }

                                if (line.words.isNotEmpty() && hasSyncedLines) {
                                    WatchDogsSyllableLine(
                                        words = line.words,
                                        isActive = isActive,
                                        isPast = isPast,
                                        positionProvider = positionProvider,
                                        textAlign = textAlign,
                                        isRtl = lineIsRtl,
                                        bounceFactor = bounceFactor,
                                        glowFactor = glowFactor,
                                        fillTransitionWidthDp = fillTransitionWidthDp,
                                    )
                                } else {
                                    Text(
                                        text = line.text,
                                        fontFamily = InterFontFamily,
                                        fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold,
                                        fontSize = if (isActive) 19.sp else 16.sp,
                                        lineHeight = if (isActive) 25.sp else 22.sp,
                                        color = if (isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.HudWhite,
                                        textAlign = textAlign,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }

                                if (showTranslations && !line.translation.isNullOrBlank()) {
                                    Text(
                                        text = line.translation,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = if (isActive) 13.sp else 12.sp,
                                        lineHeight = if (isActive) 18.sp else 16.sp,
                                        color = if (isActive) WatchDogsTokens.CtOsCyan else WatchDogsTokens.OnSurfaceMuted,
                                        textAlign = textAlign,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (isManualScrolling && hasSyncedLines) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                            .testTag("lyrics_resume_sync_button")
                            .background(WatchDogsTokens.CtOsCyan)
                            .clickable {
                                isManualScrolling = false
                                scope.launch {
                                    if (activeIndex in lines.indices) {
                                        listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "RESUME SYNC",
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = WatchDogsTokens.DarkInk,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatchDogsSyllableLine(
    words: List<LyricWord>,
    isActive: Boolean,
    isPast: Boolean,
    positionProvider: () -> Long,
    textAlign: TextAlign,
    isRtl: Boolean,
    bounceFactor: Float,
    glowFactor: Float,
    fillTransitionWidthDp: Float,
) {
    val arrangement = when (textAlign) {
        TextAlign.Center -> Arrangement.Center
        TextAlign.End -> Arrangement.End
        else -> Arrangement.Start
    }
    val mainWords = remember(words) { words.filter { !it.isBackground } }
    val bgWords = remember(words) { words.filter { it.isBackground } }
    val allBackground = mainWords.isEmpty() && bgWords.isNotEmpty()

    if (mainWords.isNotEmpty()) {
        val baseSize = if (isActive) 19f else 16f
        val lineHeight = if (isActive) 25f else 22f
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = arrangement,
        ) {
            mainWords.forEach { word ->
                if (word.text == " ") {
                    Text(
                        text = " ",
                        fontFamily = InterFontFamily,
                        fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold,
                        fontSize = baseSize.sp,
                        lineHeight = lineHeight.sp,
                        color = Color.Transparent,
                    )
                    return@forEach
                }
                if (word.text == "\n") {
                    Spacer(modifier = Modifier.fillMaxWidth())
                    return@forEach
                }
                WatchDogsAnimatedSyllable(
                    word = word,
                    isLineActive = isActive,
                    isLinePast = isPast,
                    isBackground = allBackground,
                    positionProvider = positionProvider,
                    fontSizeSp = baseSize,
                    lineHeightSp = lineHeight,
                    isRtl = isRtl,
                    bounceFactor = bounceFactor,
                    glowFactor = glowFactor,
                    fillTransitionWidthDp = fillTransitionWidthDp,
                )
            }
        }
    }

    if (bgWords.isNotEmpty()) {
        val bgBaseSize = if (isActive) 14f else 12f
        val bgLineHeight = if (isActive) 19f else 16f
        if (mainWords.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
        }
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(0.85f),
            horizontalArrangement = arrangement,
        ) {
            bgWords.forEach { word ->
                if (word.text == " ") {
                    Text(
                        text = " ",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = bgBaseSize.sp,
                        lineHeight = bgLineHeight.sp,
                        color = Color.Transparent,
                    )
                    return@forEach
                }
                if (word.text == "\n") {
                    Spacer(modifier = Modifier.fillMaxWidth())
                    return@forEach
                }
                WatchDogsAnimatedSyllable(
                    word = word,
                    isLineActive = isActive,
                    isLinePast = isPast,
                    isBackground = true,
                    positionProvider = positionProvider,
                    fontSizeSp = bgBaseSize,
                    lineHeightSp = bgLineHeight,
                    isRtl = isRtl,
                    bounceFactor = bounceFactor,
                    glowFactor = glowFactor,
                    fillTransitionWidthDp = fillTransitionWidthDp,
                )
            }
        }
    }
}

@Composable
private fun WatchDogsAnimatedSyllable(
    word: LyricWord,
    isLineActive: Boolean,
    isLinePast: Boolean,
    isBackground: Boolean,
    positionProvider: () -> Long,
    fontSizeSp: Float,
    lineHeightSp: Float,
    isRtl: Boolean,
    bounceFactor: Float,
    glowFactor: Float,
    fillTransitionWidthDp: Float,
) {
    val currentPositionMs = positionProvider()
    val progress = computeSyllableProgress(
        positionMs = currentPositionMs,
        startMs = word.startMs,
        endMs = word.endMs,
    )
    val isWordComplete = currentPositionMs >= word.endMs
    val isWordActive = isLineActive && currentPositionMs in word.startMs until word.endMs

    val sinProgress = sin(progress * PI).toFloat()
    val wordScale = if (isLineActive) 1f + (0.015f * bounceFactor * sinProgress) else 1f
    val targetFloat = if (isWordActive) -3.5f * bounceFactor * sinProgress else 0f
    val floatOffset by animateFloatAsState(
        targetValue = targetFloat,
        animationSpec = tween(
            durationMillis = if (isWordActive) 50 else 300,
            easing = FastOutSlowInEasing,
        ),
        label = "wdSyllableFloat",
    )

    val glowProgress = (progress * 2f).coerceAtMost(1f)
    val glowAlpha = if (isWordActive) glowProgress * 0.45f * glowFactor else 0f
    val glowRadius = if (isWordActive) glowProgress * 12f * glowFactor else 0f

    val fontWeight = if (isLineActive || isLinePast) FontWeight.Black else FontWeight.Bold
    val fontStyle = if (isBackground) FontStyle.Italic else FontStyle.Normal
    val baseColor = WatchDogsTokens.HudWhite.copy(
        alpha = when {
            isLineActive -> if (isBackground) 0.28f else 0.35f
            isBackground -> 0.75f
            else -> 1f
        },
    )
    val activeFillColor = WatchDogsTokens.DedSecMint.copy(
        alpha = if (isBackground) 0.80f else 1f,
    )
    val glowPadding = 8.dp

    Box(
        modifier = Modifier
            .layout { measurable, constraints ->
                val glowPaddingPx = glowPadding.roundToPx()
                val looseConstraints = constraints.copy(
                    minWidth = 0,
                    maxWidth = constraints.maxWidth,
                    minHeight = 0,
                    maxHeight = Constraints.Infinity,
                )
                val placeable = measurable.measure(looseConstraints)
                val coreWidth = (placeable.width - glowPaddingPx * 2).coerceAtLeast(0)
                val coreHeight = (placeable.height - glowPaddingPx * 2).coerceAtLeast(0)
                layout(coreWidth, coreHeight) {
                    placeable.place(-glowPaddingPx, -glowPaddingPx)
                }
            }
            .graphicsLayer {
                clip = false
                translationY = floatOffset * density
                scaleX = wordScale
                scaleY = wordScale
            },
    ) {
        Text(
            text = word.text,
            style = TextStyle(
                fontFamily = InterFontFamily,
                fontWeight = fontWeight,
                fontStyle = fontStyle,
                fontSize = fontSizeSp.sp,
                lineHeight = lineHeightSp.sp,
            ),
            color = baseColor,
            modifier = Modifier.padding(glowPadding),
        )

        if (isLineActive && (isWordComplete || isWordActive) || isLinePast) {
            Text(
                text = word.text,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = fontWeight,
                    fontStyle = fontStyle,
                    fontSize = fontSizeSp.sp,
                    lineHeight = lineHeightSp.sp,
                    shadow = if (glowAlpha > 0f) {
                        Shadow(
                            color = WatchDogsTokens.DedSecMint.copy(alpha = glowAlpha),
                            offset = Offset.Zero,
                            blurRadius = glowRadius.coerceAtLeast(1f),
                        )
                    } else {
                        null
                    },
                ),
                color = activeFillColor,
                modifier = if (isWordActive && !isWordComplete) {
                    Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val edgeWidth = fillTransitionWidthDp.dp.toPx()
                            val center = if (isRtl) {
                                size.width - ((size.width + edgeWidth * 2) * progress - edgeWidth)
                            } else {
                                (size.width + edgeWidth * 2) * progress - edgeWidth
                            }
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = if (isRtl) {
                                        listOf(Color.Transparent, Color.Black)
                                    } else {
                                        listOf(Color.Black, Color.Transparent)
                                    },
                                    startX = center - edgeWidth,
                                    endX = center + edgeWidth,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                        .padding(glowPadding)
                } else {
                    Modifier.padding(glowPadding)
                },
            )
        }
    }
}

@Composable
private fun WatchDogsInstrumentalLine(
    startMs: Long,
    endMs: Long,
    isActive: Boolean,
    positionProvider: () -> Long,
) {
    val currentPos = positionProvider()
    val duration = (endMs - startMs).coerceAtLeast(1L)
    val fraction = if (isActive && endMs > startMs) {
        ((currentPos - startMs).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else if (currentPos >= endMs && endMs > 0L) {
        1f
    } else {
        0f
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "♪ INSTRUMENTAL",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = if (isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.OnSurfaceMuted,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(3.dp)
                .background(WatchDogsTokens.BorderStroke),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = fraction)
                    .height(3.dp)
                    .background(if (isActive) WatchDogsTokens.DedSecMint else WatchDogsTokens.CtOsCyan),
            )
        }
    }
}
