package com.suvo.playtube.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.data.model.UiThemeStyle
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeAdaptiveSurface
import com.suvo.playtube.ui.theme.PlayTubeTokens

@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasOverlayPermission: Boolean,
    onOpenWebSignIn: () -> Unit,
    onSwitchToGuest: () -> Unit,
    onSelectUiStyle: (UiThemeStyle) -> Unit,
    onToggleDynamicTheme: (Boolean) -> Unit,
    onToggleBackgroundPlay: (Boolean) -> Unit,
    onToggleAutoPip: (Boolean) -> Unit,
    onSelectQuality: (Int) -> Unit,
    onRequestOverlayPermission: () -> Unit
) {
    val palette = LocalDynamicPalette.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = PlayTubeTokens.HorizontalPadding,
            end = PlayTubeTokens.HorizontalPadding,
            top = 16.dp,
            bottom = 156.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            PlayTubeAdaptiveSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("YouTube Account Mode", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UiModeOptionCard(
                            title = "YouTube Web Sign-In",
                            subtitle = if (settings.isSignedIn) "Signed in (cookies active)" else "Personalized Home feed",
                            selected = settings.isSignedIn,
                            onClick = onOpenWebSignIn,
                            modifier = Modifier.weight(1f)
                        )
                        UiModeOptionCard(
                            title = "Guest Mode",
                            subtitle = if (!settings.isSignedIn) "Active (no login needed)" else "Switch to guest feed",
                            selected = !settings.isSignedIn,
                            onClick = onSwitchToGuest,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            PlayTubeAdaptiveSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("UI Style Engine", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UiModeOptionCard(
                            title = "iOS Liquid Glass",
                            subtitle = "Android 12+ glass & rim",
                            selected = settings.uiThemeStyle == UiThemeStyle.LIQUID_GLASS,
                            onClick = { onSelectUiStyle(UiThemeStyle.LIQUID_GLASS) },
                            modifier = Modifier.weight(1f)
                        )
                        UiModeOptionCard(
                            title = "Material Compose",
                            subtitle = "Material 3 Dynamic You",
                            selected = settings.uiThemeStyle == UiThemeStyle.MATERIAL_COMPOSE,
                            onClick = { onSelectUiStyle(UiThemeStyle.MATERIAL_COMPOSE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            PlayTubeAdaptiveSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingToggleRow(
                        title = "Thumbnail Dynamic UI",
                        subtitle = "Adapt glow & accent colors from video thumbnails",
                        checked = settings.dynamicThumbnailUi,
                        onCheckedChange = onToggleDynamicTheme
                    )
                    SettingToggleRow(
                        title = "Background Playback",
                        subtitle = "Keep audio running with media notification controls",
                        checked = settings.backgroundPlayEnabled,
                        onCheckedChange = onToggleBackgroundPlay
                    )
                    SettingToggleRow(
                        title = "Auto Picture-in-Picture",
                        subtitle = "Shrink video into PiP window when pressing Home",
                        checked = settings.autoPipOnLeave,
                        onCheckedChange = onToggleAutoPip
                    )
                }
            }
        }

        item {
            PlayTubeAdaptiveSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Default Video Quality", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(360, 480, 720, 1080).forEach { q ->
                            val selected = settings.preferredQualityHeight == q
                            PlayTubeAdaptiveSurface(
                                cornerRadius = PlayTubeTokens.PillRadius,
                                elevated = selected,
                                modifier = Modifier.weight(1f).clickable { onSelectQuality(q) }
                            ) {
                                Text(
                                    text = "${q}p",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.accent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.align(Alignment.Center).padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            PlayTubeAdaptiveSurface(
                modifier = Modifier.fillMaxWidth().clickable { if (!hasOverlayPermission) onRequestOverlayPermission() }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Floating Window Permission", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (hasOverlayPermission) "Granted" else "Tap to allow overlay player",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasOverlayPermission) palette.accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UiModeOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current
    PlayTubeAdaptiveSurface(elevated = selected, modifier = modifier.clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = if (selected) palette.accent else MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
