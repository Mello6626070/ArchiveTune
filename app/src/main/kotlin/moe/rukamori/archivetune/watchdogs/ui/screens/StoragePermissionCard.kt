package moe.rukamori.archivetune.watchdogs.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.rukamori.archivetune.ui.theme.BarlowCondensedFontFamily
import moe.rukamori.archivetune.ui.theme.InterFontFamily
import moe.rukamori.archivetune.watchdogs.WatchDogsTokens

private val MutedSlateLabel = Color(0xFF9AB0C8)

/**
 * In-theme access-denied panel displayed when local audio permission is missing.
 */
@Composable
fun StoragePermissionCard(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
    bottomFirst: Boolean = false,
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = if (bottomFirst) Alignment.BottomCenter else Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(WatchDogsTokens.PanelFill)
                .border(1.dp, WatchDogsTokens.CtOsCyan),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WatchDogsTokens.CtOsCyan)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "SYSTEM // STORAGE ACCESS REQUIRED",
                    fontFamily = BarlowCondensedFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = WatchDogsTokens.DarkInk,
                )
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = WatchDogsTokens.DarkInk,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Local audio indexing is blocked until device media permission is granted.",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = WatchDogsTokens.HudWhite,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .background(WatchDogsTokens.DedSecMint)
                            .clickable(onClick = onRequestPermission)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "GRANT ACCESS",
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = WatchDogsTokens.DedSecMintDarkText,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .border(1.dp, WatchDogsTokens.BorderStroke)
                            .clickable {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null),
                                )
                                context.startActivity(intent)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "SYSTEM SETTINGS",
                            fontFamily = BarlowCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MutedSlateLabel,
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}
