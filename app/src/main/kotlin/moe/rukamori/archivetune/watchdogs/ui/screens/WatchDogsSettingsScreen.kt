package moe.rukamori.archivetune.watchdogs.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import moe.rukamori.archivetune.BuildConfig
import moe.rukamori.archivetune.LeakCanaryController
import moe.rukamori.archivetune.LeakCanaryToggle
import moe.rukamori.archivetune.constants.AccountNameKey
import moe.rukamori.archivetune.constants.AudioQualityKey
import moe.rukamori.archivetune.constants.ContentCountryKey
import moe.rukamori.archivetune.constants.CrossfadeDurationKey
import moe.rukamori.archivetune.constants.CrossfadeEnabledKey
import moe.rukamori.archivetune.constants.DiscordTokenKey
import moe.rukamori.archivetune.constants.EnableBetterLyricsKey
import moe.rukamori.archivetune.constants.EnableDiscordRPCKey
import moe.rukamori.archivetune.constants.EnableLrcLibKey
import moe.rukamori.archivetune.constants.InnerTubeCookieKey
import moe.rukamori.archivetune.constants.MaxSongCacheSizeKey
import moe.rukamori.archivetune.constants.SpotifyAccountNameKey
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.utils.dataStore
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens
import java.util.Locale

data class SettingsSummaryMetrics(
    val accountName: String = "Roci Music User",
    val accountBadge: String = "READY",
    val accountServicesLine: String = "YT • SPOTIFY • LAST.FM",
    val audioQualityLabel: String = "32-BIT HQ",
    val fadeValueLabel: String = "OFF",
    val fadeEnabled: Boolean = false,
    val togetherPeerStatus: String = "STANDBY",
    val togetherActive: Boolean = false,
    val lyricsProviderLabel: String = "LRCLIB",
    val discordStatusLabel: String = "OFF",
    val discordLinked: Boolean = false,
    val contentRegionLabel: String = "GLOBAL",
    val storageCacheLabel: String = "1.0 GB",
    val localScanLabel: String = "0 SCAN",
    val versionBadge: String = "v${BuildConfig.VERSION_NAME}",
    val leakCanaryEnabled: Boolean = false,
)

data class SettingsModuleRoute(
    val id: String,
    val tag: String,
    val title: String,
    val route: String,
    val accentIsCyan: Boolean = true,
)

val WatchDogsSettingsDirectoryModules: List<SettingsModuleRoute> = listOf(
    SettingsModuleRoute("account", "SYNC", "Account & Login", "settings/account"),
    SettingsModuleRoute("appearance", "UI", "Appearance & Theme", "settings/appearance"),
    SettingsModuleRoute("player", "DSP", "Audio & Playback", "settings/player"),
    SettingsModuleRoute("lyrics", "TEXT", "Lyrics Providers", "settings/lyrics"),
    SettingsModuleRoute("modules", "EXT", "Modules & Plugins", "settings/modules", accentIsCyan = false),
    SettingsModuleRoute("integration", "LINK", "Integrations", "settings/integration"),
    SettingsModuleRoute("ai_integration", "AI", "AI Integration", "settings/ai_integration"),
    SettingsModuleRoute("lastfm", "SCROBBLE", "Last.fm & ListenBrainz", "settings/lastfm", accentIsCyan = false),
    SettingsModuleRoute("discord", "RPC", "Discord Rich Presence", "settings/discord"),
    SettingsModuleRoute("canvas", "VIDEO", "Motion Canvas", "settings/canvas"),
    SettingsModuleRoute("content", "LOCALE", "Content & Region", "settings/content"),
    SettingsModuleRoute("android_auto", "CAR", "Android Auto", "settings/android_auto", accentIsCyan = false),
    SettingsModuleRoute("internet", "NET", "Network & Proxy", "settings/internet"),
    SettingsModuleRoute("storage", "DISK", "Storage & Cache", "settings/storage"),
    SettingsModuleRoute("privacy", "RULES", "Behavior & Privacy", "settings/privacy"),
    SettingsModuleRoute("backup_restore", "ZIP", "Backup & Restore", "settings/backup_restore", accentIsCyan = false),
    SettingsModuleRoute("stats", "LOGS", "Listening Stats", "stats"),
    SettingsModuleRoute("hidden_playlists", "FILTER", "Hidden Playlists", "settings/hidden_playlists"),
    SettingsModuleRoute("palette_picker", "COLOR", "Palette Picker", "settings/appearance/palette_picker"),
    SettingsModuleRoute("lyrics_anim", "MOTION", "Lyrics Animations", "settings/appearance/lyrics_animations"),
    SettingsModuleRoute("aod", "AOD", "AOD Display", "settings/appearance/aod_customized"),
    SettingsModuleRoute("logcat", "TRACE", "Live Logcat", "settings/logcat", accentIsCyan = false),
    SettingsModuleRoute("misc", "DEV", "Developer & Misc", "settings/misc"),
    SettingsModuleRoute("about", "INFO", "About & Build", "settings/about"),
)

fun buildSettingsSummaryMetrics(
    accountName: String?,
    hasInnerTubeCookie: Boolean,
    hasSpotifyAccount: Boolean,
    audioQualityRaw: String?,
    crossfadeEnabled: Boolean,
    crossfadeDurationSec: Float,
    togetherActive: Boolean,
    togetherPeerCount: Int,
    lrclibEnabled: Boolean,
    betterLyricsEnabled: Boolean,
    discordRpcEnabled: Boolean,
    hasDiscordToken: Boolean,
    contentCountry: String?,
    maxSongCacheMb: Int,
    localTrackCount: Int,
    versionName: String = BuildConfig.VERSION_NAME,
    leakCanaryEnabled: Boolean = false,
): SettingsSummaryMetrics {
    val cleanAccount = accountName?.trim()?.takeIf { it.isNotEmpty() } ?: "Roci Music User"
    val synced = hasInnerTubeCookie || hasSpotifyAccount
    val qualityLabel = when (audioQualityRaw?.uppercase(Locale.US)) {
        "HIGH" -> "HIGH HQ"
        "LOW" -> "LOW DATA"
        "AUTO" -> "AUTO HQ"
        else -> "32-BIT HQ"
    }
    val fadeLabel = if (crossfadeEnabled) {
        String.format(Locale.US, "%.1fs", crossfadeDurationSec.coerceAtLeast(0.5f))
    } else {
        "OFF"
    }
    val togetherStatus = when {
        togetherActive && togetherPeerCount > 0 -> "$togetherPeerCount PEERS LIVE"
        togetherActive -> "ROOM LIVE"
        else -> "SYNC READY"
    }
    val lyricsLabel = when {
        betterLyricsEnabled && lrclibEnabled -> "LRCLIB+"
        betterLyricsEnabled -> "BETTERLRC"
        lrclibEnabled -> "LRCLIB"
        else -> "BUILTIN"
    }
    val discordLinked = discordRpcEnabled && hasDiscordToken
    val country = contentCountry?.trim()?.takeIf { it.isNotEmpty() && !it.equals("SYSTEM", ignoreCase = true) }
        ?.uppercase(Locale.US) ?: "GLOBAL"
    val cacheLabel = when {
        maxSongCacheMb < 0 -> "UNLIMITED"
        maxSongCacheMb >= 1024 -> String.format(Locale.US, "%.1f GB", maxSongCacheMb / 1024f)
        else -> "$maxSongCacheMb MB"
    }

    return SettingsSummaryMetrics(
        accountName = cleanAccount,
        accountBadge = if (synced) "SYNCED" else "LOCAL",
        accountServicesLine = "YT • SPOTIFY • LAST.FM",
        audioQualityLabel = qualityLabel,
        fadeValueLabel = fadeLabel,
        fadeEnabled = crossfadeEnabled,
        togetherPeerStatus = togetherStatus,
        togetherActive = togetherActive,
        lyricsProviderLabel = lyricsLabel,
        discordStatusLabel = if (discordLinked) "LINKED" else "OFF",
        discordLinked = discordLinked,
        contentRegionLabel = country,
        storageCacheLabel = cacheLabel,
        localScanLabel = "$localTrackCount SCAN",
        versionBadge = "v$versionName",
        leakCanaryEnabled = leakCanaryEnabled,
    )
}

@Composable
fun WatchDogsSettingsScreen(
    localTrackCount: Int,
    togetherActive: Boolean,
    togetherPeerCount: Int,
    onBack: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    onOpenTogether: () -> Unit,
    onOpenLocalScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val leakCanaryKey = remember { booleanPreferencesKey(LeakCanaryToggle.PREFERENCE_KEY) }
    val prefsFlow = remember(context, localTrackCount, togetherActive, togetherPeerCount) {
        context.dataStore.data.map { prefs ->
            buildSettingsSummaryMetrics(
                accountName = prefs[AccountNameKey] ?: prefs[SpotifyAccountNameKey],
                hasInnerTubeCookie = !prefs[InnerTubeCookieKey].isNullOrBlank(),
                hasSpotifyAccount = !prefs[SpotifyAccountNameKey].isNullOrBlank(),
                audioQualityRaw = prefs[AudioQualityKey],
                crossfadeEnabled = prefs[CrossfadeEnabledKey] ?: false,
                crossfadeDurationSec = prefs[CrossfadeDurationKey] ?: 4.5f,
                togetherActive = togetherActive,
                togetherPeerCount = togetherPeerCount,
                lrclibEnabled = prefs[EnableLrcLibKey] ?: true,
                betterLyricsEnabled = prefs[EnableBetterLyricsKey] ?: true,
                discordRpcEnabled = prefs[EnableDiscordRPCKey] ?: false,
                hasDiscordToken = !prefs[DiscordTokenKey].isNullOrBlank(),
                contentCountry = prefs[ContentCountryKey],
                maxSongCacheMb = prefs[MaxSongCacheSizeKey] ?: 1024,
                localTrackCount = localTrackCount,
                leakCanaryEnabled = prefs[leakCanaryKey] ?: false,
            )
        }
    }
    val metrics by prefsFlow.collectAsState(
        initial = buildSettingsSummaryMetrics(
            accountName = null,
            hasInnerTubeCookie = false,
            hasSpotifyAccount = false,
            audioQualityRaw = null,
            crossfadeEnabled = false,
            crossfadeDurationSec = 4.5f,
            togetherActive = togetherActive,
            togetherPeerCount = togetherPeerCount,
            lrclibEnabled = true,
            betterLyricsEnabled = true,
            discordRpcEnabled = false,
            hasDiscordToken = false,
            contentCountry = null,
            maxSongCacheMb = 1024,
            localTrackCount = localTrackCount,
        ),
    )

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val directoryCols = if (isLandscape) 3 else 2
    val directoryRows = remember(directoryCols) {
        WatchDogsSettingsDirectoryModules.chunked(directoryCols)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WatchDogsTokens.SlateCanvas)
            .testTag("watchdogs_settings_screen"),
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
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
                    .testTag("settings_back_button")
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "< BACK",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = WatchDogsTokens.CtOsCyan,
                )
            }
            Text(
                text = "SETTINGS",
                fontFamily = BarlowCondensedFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                letterSpacing = 1.2.sp,
                color = WatchDogsTokens.HudWhite,
            )
            Text(
                text = "30+",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
            )
        }

        // Mint Ready Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .background(WatchDogsTokens.DedSecMint)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(WatchDogsTokens.DarkInk),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = WatchDogsTokens.DedSecMint,
                    modifier = Modifier.size(10.dp),
                )
            }
            Text(
                text = "Audio Engine READY! • All Services Connected",
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = WatchDogsTokens.DarkInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Scrollable Bento + Full Directory
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "quick_settings_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "QUICK SETTINGS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.OnSurfaceMuted,
                    )
                    Text(
                        text = "30+ MODULES",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                }
            }

            // Row 1: Account (2 cols) + Display (1 col) + Audio (1 col)
            item(key = "bento_row_1") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(2f)
                            .fillMaxHeight()
                            .defaultMinSize(minHeight = 76.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(2.dp, WatchDogsTokens.HudWhite)
                            .clickable { onNavigateRoute("settings/account") }
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "ACCOUNT",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                color = WatchDogsTokens.DedSecMint,
                            )
                            Box(
                                modifier = Modifier
                                    .background(WatchDogsTokens.DedSecMint)
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = metrics.accountBadge,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 8.sp,
                                    color = WatchDogsTokens.DarkInk,
                                )
                            }
                        }
                        Column {
                            Text(
                                text = metrics.accountName,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = WatchDogsTokens.HudWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = metrics.accountServicesLine,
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
                            .fillMaxHeight()
                            .defaultMinSize(minHeight = 76.dp)
                            .background(WatchDogsTokens.PanelElevatedFill)
                            .border(1.dp, WatchDogsTokens.CtOsCyan.copy(alpha = 0.7f))
                            .clickable { onNavigateRoute("settings/appearance") }
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "DISPLAY",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.CtOsCyan,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .border(1.dp, WatchDogsTokens.CtOsCyan, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "◧",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = WatchDogsTokens.CtOsCyan,
                            )
                        }
                        Text(
                            text = "THEME & UI",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = WatchDogsTokens.HudWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .defaultMinSize(minHeight = 76.dp)
                            .background(WatchDogsTokens.PanelElevatedFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .clickable { onNavigateRoute("settings/player") }
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "AUDIO",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.CtOsCyan,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(WatchDogsTokens.PanelFill)
                                .border(1.dp, WatchDogsTokens.DedSecMint, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "≡",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = WatchDogsTokens.DedSecMint,
                            )
                        }
                        Text(
                            text = metrics.audioQualityLabel,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = WatchDogsTokens.HudWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Row 2: Fade (1 col) + Music Together (2 cols) + Lyrics (1 col)
            item(key = "bento_row_2") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .defaultMinSize(minHeight = 72.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .clickable { onNavigateRoute("settings/player") }
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "FADE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.OnSurfaceMuted,
                        )
                        Text(
                            text = metrics.fadeValueLabel,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = if (metrics.fadeEnabled) WatchDogsTokens.DedSecMint else WatchDogsTokens.OnSurfaceMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = if (metrics.fadeEnabled) "ON" else "OFF",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = if (metrics.fadeEnabled) WatchDogsTokens.DedSecMint else WatchDogsTokens.OnSurfaceMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(2f)
                            .fillMaxHeight()
                            .defaultMinSize(minHeight = 72.dp)
                            .background(WatchDogsTokens.PanelElevatedFill)
                            .border(2.dp, WatchDogsTokens.CtOsCyan)
                            .testTag("settings_together_tile")
                            .clickable(onClick = onOpenTogether)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "MUSIC TOGETHER",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                color = WatchDogsTokens.CtOsCyan,
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(WatchDogsTokens.DedSecMint),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sync Rooms",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = WatchDogsTokens.HudWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = metrics.togetherPeerStatus,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    color = WatchDogsTokens.DedSecMint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(WatchDogsTokens.CtOsCyan),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ">",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    color = WatchDogsTokens.DarkInk,
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .defaultMinSize(minHeight = 72.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .clickable { onNavigateRoute("settings/lyrics") }
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "LYRICS",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.CtOsCyan,
                        )
                        Text(
                            text = "AI",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = WatchDogsTokens.HudWhite,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = metrics.lyricsProviderLabel,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.sp,
                            color = WatchDogsTokens.OnSurfaceMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Row 3: Discord + Content + Storage + Local
            item(key = "bento_row_3") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SettingsCompactTile(
                        tag = "DISCORD",
                        title = "RPC",
                        status = metrics.discordStatusLabel,
                        statusColor = if (metrics.discordLinked) WatchDogsTokens.DedSecMint else WatchDogsTokens.OnSurfaceMuted,
                        onClick = { onNavigateRoute("settings/discord") },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    SettingsCompactTile(
                        tag = "CONTENT",
                        title = "REGION",
                        status = metrics.contentRegionLabel,
                        statusColor = WatchDogsTokens.OnSurfaceMuted,
                        onClick = { onNavigateRoute("settings/content") },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    SettingsCompactTile(
                        tag = "STORAGE",
                        title = "CACHE",
                        status = metrics.storageCacheLabel,
                        statusColor = WatchDogsTokens.CtOsCyan,
                        onClick = { onNavigateRoute("settings/storage") },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    SettingsCompactTile(
                        tag = "LOCAL",
                        title = "M3U8",
                        status = metrics.localScanLabel,
                        statusColor = WatchDogsTokens.DedSecMint,
                        onClick = onOpenLocalScan,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }

            // Row 4: Backup & Logcat (2 cols) + Build (2 cols, white)
            item(key = "bento_row_4") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(2f)
                            .fillMaxHeight()
                            .defaultMinSize(minHeight = 56.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .clickable { onNavigateRoute("settings/backup_restore") }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BACKUP & LOGCAT",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                color = WatchDogsTokens.OnSurfaceMuted,
                            )
                            Text(
                                text = "Export DB / Logs",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                color = WatchDogsTokens.HudWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "ZIP",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = WatchDogsTokens.CtOsCyan,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(2f)
                            .fillMaxHeight()
                            .defaultMinSize(minHeight = 56.dp)
                            .background(WatchDogsTokens.HudWhite)
                            .border(1.dp, WatchDogsTokens.HudWhite)
                            .clickable { onNavigateRoute("settings/about") }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BUILD",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                color = WatchDogsTokens.MutedLightText,
                            )
                            Text(
                                text = "About & Updates",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                color = WatchDogsTokens.DarkInk,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(WatchDogsTokens.DarkInk)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = metrics.versionBadge,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = WatchDogsTokens.CtOsCyan,
                            )
                        }
                    }
                }
            }

            if (BuildConfig.LEAK_CANARY_TOGGLE_AVAILABLE) {
                item(key = "bento_leak_canary") {
                    val enabled = metrics.leakCanaryEnabled
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .background(WatchDogsTokens.PanelFill)
                            .border(
                                1.dp,
                                if (enabled) WatchDogsTokens.DedSecMint else WatchDogsTokens.BorderStroke,
                            )
                            .testTag("settings_leak_canary_toggle")
                            .clickable {
                                val next = !enabled
                                LeakCanaryController.setEnabled(context, next)
                                scope.launch {
                                    context.dataStore.edit { prefs ->
                                        prefs[leakCanaryKey] = next
                                    }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DIAGNOSTICS",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp,
                                color = WatchDogsTokens.OnSurfaceMuted,
                            )
                            Text(
                                text = "LeakCanary",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = WatchDogsTokens.HudWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(
                                    if (enabled) WatchDogsTokens.DedSecMint else WatchDogsTokens.PanelElevatedFill,
                                )
                                .border(
                                    1.dp,
                                    if (enabled) WatchDogsTokens.DedSecMint else WatchDogsTokens.BorderStroke,
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (enabled) "ENABLED" else "DISABLED",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = if (enabled) WatchDogsTokens.DarkInk else WatchDogsTokens.OnSurfaceMuted,
                            )
                        }
                    }
                }
            }

            // Full 30+ ArchiveTune Modules Directory
            item(key = "all_modules_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ALL MODULES DIRECTORY",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.CtOsCyan,
                    )
                    Text(
                        text = "${WatchDogsSettingsDirectoryModules.size} ROUTES",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = WatchDogsTokens.OnSurfaceMuted,
                    )
                }
            }

            items(directoryRows, key = { row -> row.joinToString("_") { it.id } }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pair.forEach { mod ->
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp)
                                .background(WatchDogsTokens.PanelFill)
                                .border(1.dp, WatchDogsTokens.BorderStroke)
                                .clickable { onNavigateRoute(mod.route) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = mod.title,
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = WatchDogsTokens.HudWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = mod.tag,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                color = if (mod.accentIsCyan) WatchDogsTokens.CtOsCyan else WatchDogsTokens.DedSecMint,
                            )
                        }
                    }
                    repeat(directoryCols - pair.size) {
                        Box(modifier = Modifier.weight(1f))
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
                text = "PREFERENCES SYNCED",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = WatchDogsTokens.OnSurfaceMuted,
            )
            Text(
                text = "ALL SERVICES READY",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = WatchDogsTokens.CtOsCyan,
            )
        }
    }
}

@Composable
private fun SettingsCompactTile(
    tag: String,
    title: String,
    status: String,
    statusColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 66.dp)
            .background(WatchDogsTokens.PanelFill)
            .border(1.dp, WatchDogsTokens.BorderStroke)
            .clickable(onClick = onClick)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = tag,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp,
            color = WatchDogsTokens.OnSurfaceMuted,
            maxLines = 1,
        )
        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 11.sp,
            color = WatchDogsTokens.HudWhite,
            maxLines = 1,
        )
        Text(
            text = status,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp,
            color = statusColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
