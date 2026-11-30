package com.suvo.playtube.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.data.model.UiThemeStyle
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.SuvoLiquidToggle

@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasOverlayPermission: Boolean,
    onOpenWebSignIn: () -> Unit,
    onSwitchToGuest: () -> Unit,
    onSelectUiStyle: (UiThemeStyle) -> Unit,
    onToggleDynamicTheme: (Boolean) -> Unit,
    onToggleLiquidGlassBlur: (Boolean) -> Unit,
    onToggleBackgroundPlay: (Boolean) -> Unit,
    onToggleAutoPip: (Boolean) -> Unit,
    onSelectQuality: (Int) -> Unit,
    onRequestOverlayPermission: () -> Unit
) {
    val palette = LocalDynamicPalette.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = PlayTubeTokens.HorizontalPadding,
            end = PlayTubeTokens.HorizontalPadding,
            top = 18.dp,
            bottom = 164.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
        }

        item {
            SettingsGroupCard(title = "YouTube Account") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SegmentOption(
                        title = "Web Sign-In",
                        subtitle = if (settings.isSignedIn) "Cookies active" else "Personal feed",
                        selected = settings.isSignedIn,
                        onClick = onOpenWebSignIn,
                        modifier = Modifier.weight(1f)
                    )
                    SegmentOption(
                        title = "Guest Mode",
                        subtitle = if (!settings.isSignedIn) "Active" else "No sign-in",
                        selected = !settings.isSignedIn,
                        onClick = onSwitchToGuest,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            SettingsGroupCard(title = "UI Style Engine") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SegmentOption(
                        title = "Suvo Liquid Glass",
                        subtitle = "G2 squircle & blur",
                        selected = settings.uiThemeStyle == UiThemeStyle.LIQUID_GLASS,
                        onClick = { onSelectUiStyle(UiThemeStyle.LIQUID_GLASS) },
                        modifier = Modifier.weight(1f)
                    )
                    SegmentOption(
                        title = "Material Compose",
                        subtitle = "Material 3 Dynamic",
                        selected = settings.uiThemeStyle == UiThemeStyle.MATERIAL_COMPOSE,
                        onClick = { onSelectUiStyle(UiThemeStyle.MATERIAL_COMPOSE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            SettingsGroupCard(title = "Experience & Playback") {
                LiquidToggleRow(
                    title = "Liquid Glass + Blur",
                    subtitle = "OFF: Pure crystal optical glass • ON: Frosted blur + glass",
                    checked = settings.liquidGlassBlur,
                    onCheckedChange = onToggleLiquidGlassBlur
                )
                LiquidToggleRow(
                    title = "Thumbnail Dynamic UI",
                    subtitle = "Blurred artwork backdrop & dynamic colors",
                    checked = settings.dynamicThumbnailUi,
                    onCheckedChange = onToggleDynamicTheme
                )
                Spacer(modifier = Modifier.height(14.dp))
                LiquidToggleRow(
                    title = "Background Playback",
                    subtitle = "Keep audio running with media notification controls",
                    checked = settings.backgroundPlayEnabled,
                    onCheckedChange = onToggleBackgroundPlay
                )
                Spacer(modifier = Modifier.height(14.dp))
                LiquidToggleRow(
                    title = "Auto Picture-in-Picture",
                    subtitle = "Shrink video to PiP window when pressing Home",
                    checked = settings.autoPipOnLeave,
                    onCheckedChange = onToggleAutoPip
                )
            }
        }

        item {
            SettingsGroupCard(title = "Default Video Quality") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(360, 480, 720, 1080).forEach { q ->
                        val selected = settings.preferredQualityHeight == q
                        SuvoGlassSurface(
                            cornerRadius = PlayTubeTokens.PillRadius,
                            elevated = selected,
                            liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                            onClick = { onSelectQuality(q) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${q}p",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.align(Alignment.Center).padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsGroupCard(title = "Floating Window") {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { if (!hasOverlayPermission) onRequestOverlayPermission() },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Overlay Permission", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = if (hasOverlayPermission) "Granted — Floating player ready" else "Tap to allow drawing over other apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasOverlayPermission) palette.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // About & Developer Credits (GitHub: inmsuvo | Telegram: @inmsuvo)
        item {
            SettingsGroupCard(title = "About PlayTube") {
                Text("PlayTube v2.0", style = MaterialTheme.typography.titleMedium, color = palette.primary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Crafted by Suvo (@inmsuvo) • Native Jetpack Compose YouTube client with Suvo Liquid Glass UI, progressive stream caching, playlists & background playback.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SuvoGlassSurface(
                        cornerRadius = PlayTubeTokens.PillRadius,
                        elevated = true,
                        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/inmsuvo")))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.Center).padding(vertical = 11.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("GitHub: inmsuvo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    SuvoGlassSurface(
                        cornerRadius = PlayTubeTokens.PillRadius,
                        elevated = true,
                        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/inmsuvo")))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.Center).padding(vertical = 11.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("TG: @inmsuvo", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(title: String, content: @Composable () -> Unit) {
    val palette = LocalDynamicPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(G2SquircleShape(PlayTubeTokens.CardRadius))
                .background(palette.surfaceLow.copy(alpha = 0.80f))
                .padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SegmentOption(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalDynamicPalette.current
    SuvoGlassSurface(
        cornerRadius = PlayTubeTokens.RowRadius,
        elevated = selected,
        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = if (selected) palette.primary else MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LiquidToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SuvoLiquidToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}
