package com.suvo.playtube.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.suvo.playtube.data.model.AppSettings
import com.suvo.playtube.data.model.StreamEngine
import com.suvo.playtube.data.model.UiThemeStyle
import com.suvo.playtube.ui.theme.G2SquircleShape
import com.suvo.playtube.ui.theme.LiquidChip
import com.suvo.playtube.ui.theme.LiquidListItemContainer
import com.suvo.playtube.ui.theme.LiquidPillButton
import com.suvo.playtube.ui.theme.LiquidStyle
import com.suvo.playtube.ui.theme.LiquidToggle
import com.suvo.playtube.ui.theme.LocalDynamicPalette
import com.suvo.playtube.ui.theme.PlayTubeTokens
import com.suvo.playtube.ui.theme.SuvoGlassSurface
import com.suvo.playtube.ui.theme.verticalFadingEdge

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onOpenSignIn: () -> Unit,
    onSwitchToGuest: () -> Unit,
    onSelectUiStyle: (UiThemeStyle) -> Unit,
    onToggleDynamicTheme: (Boolean) -> Unit,
    onToggleLiquidGlassBlur: (Boolean) -> Unit,
    onToggleBeatSync: (Boolean) -> Unit,
    onToggleBackgroundPlay: (Boolean) -> Unit,
    onToggleAutoPip: (Boolean) -> Unit,
    onSelectQuality: (Int) -> Unit,
    onSelectStreamEngine: (StreamEngine) -> Unit = {},
    onToggleSponsorBlock: (Boolean) -> Unit = {},
    onToggleReturnYouTubeDislike: (Boolean) -> Unit = {}
) {
    val palette = LocalDynamicPalette.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalFadingEdge(topFade = 20.dp, bottomFade = 36.dp),
        contentPadding = PaddingValues(
            start = PlayTubeTokens.HorizontalPadding,
            end = PlayTubeTokens.HorizontalPadding,
            top = 18.dp,
            bottom = 172.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Customize Liquid Glass, playback & account",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SuvoGlassSurface(
                cornerRadius = 26.dp,
                elevated = true,
                useAmbientBackdrop = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(palette.primary.copy(alpha = 0.28f), palette.primaryContainer.copy(alpha = 0.65f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (settings.isSignedIn && settings.userAvatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = settings.userAvatarUrl,
                                    contentDescription = "Profile",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.isSignedIn) settings.userDisplayName.ifBlank { "YouTube Connected" } else "Guest Mode",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                            Text(
                                text = if (settings.isSignedIn) "Personalized feed & playlists active" else "Sign in for YouTube Home & playlists",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidPillButton(
                            label = if (settings.isSignedIn) "Reconnect" else "Sign In",
                            active = settings.isSignedIn,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 12.dp),
                            onClick = onOpenSignIn,
                            modifier = Modifier.weight(1f)
                        )
                        LiquidPillButton(
                            label = "Guest Mode",
                            active = !settings.isSignedIn,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 12.dp),
                            onClick = onSwitchToGuest,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("Appearance")
            Spacer(modifier = Modifier.height(8.dp))
            SuvoGlassSurface(
                cornerRadius = 26.dp,
                useAmbientBackdrop = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeStyleCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Liquid Glass",
                            subtitle = "Optical refraction",
                            selected = settings.uiThemeStyle == UiThemeStyle.LIQUID_GLASS,
                            onClick = { onSelectUiStyle(UiThemeStyle.LIQUID_GLASS) },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeStyleCard(
                            icon = Icons.Rounded.Palette,
                            title = "Material 3",
                            subtitle = "Dynamic tonal",
                            selected = settings.uiThemeStyle == UiThemeStyle.MATERIAL_COMPOSE,
                            onClick = { onSelectUiStyle(UiThemeStyle.MATERIAL_COMPOSE) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.BlurOn,
                        iconBg = Color(0xFF3A82F6),
                        title = "Liquid Glass + Blur",
                        subtitle = "OFF: Pure crystal glass • ON: Frosted blur",
                        checked = settings.liquidGlassBlur,
                        onCheckedChange = onToggleLiquidGlassBlur
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.Palette,
                        iconBg = Color(0xFFEC4899),
                        title = "Thumbnail Dynamic UI",
                        subtitle = "Ambient artwork backdrop & adaptive colors",
                        checked = settings.dynamicThumbnailUi,
                        onCheckedChange = onToggleDynamicTheme
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.GraphicEq,
                        iconBg = Color(0xFFF59E0B),
                        title = "Beat Sync Glow",
                        subtitle = "Thumbnail-colored glow that pulses with the bass",
                        checked = settings.beatSyncEnabled,
                        onCheckedChange = onToggleBeatSync
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("Playback")
            Spacer(modifier = Modifier.height(8.dp))
            SuvoGlassSurface(
                cornerRadius = 26.dp,
                useAmbientBackdrop = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ModernToggleRow(
                        icon = Icons.Rounded.Headphones,
                        iconBg = Color(0xFF10B981),
                        title = "Background Playback",
                        subtitle = "Keep audio playing with media controls",
                        checked = settings.backgroundPlayEnabled,
                        onCheckedChange = onToggleBackgroundPlay
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.PictureInPictureAlt,
                        iconBg = Color(0xFFF59E0B),
                        title = "Auto Picture-in-Picture",
                        subtitle = "Shrink video into PiP when leaving app",
                        checked = settings.autoPipOnLeave,
                        onCheckedChange = onToggleAutoPip
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.FastForward,
                        iconBg = Color(0xFF10B981),
                        title = "SponsorBlock Auto-Skip",
                        subtitle = "Skip sponsors, intros, outros & promos automatically",
                        checked = settings.sponsorBlockEnabled,
                        onCheckedChange = onToggleSponsorBlock
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.ThumbDown,
                        iconBg = Color(0xFFEF4444),
                        title = "Return YouTube Dislike",
                        subtitle = "Show community dislike counts in the player",
                        checked = settings.returnYouTubeDislikeEnabled,
                        onCheckedChange = onToggleReturnYouTubeDislike
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Stream Extraction Engine",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Switch between Standard extractor and Multi-Client InnerTube Ring",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeStyleCard(
                            icon = Icons.Rounded.Bolt,
                            title = "Standard",
                            subtitle = "NewPipe + InnerTube",
                            selected = settings.streamEngine == StreamEngine.STANDARD,
                            onClick = { onSelectStreamEngine(StreamEngine.STANDARD) },
                            modifier = Modifier.weight(1f)
                        )
                        ThemeStyleCard(
                            icon = Icons.Rounded.Hub,
                            title = "Multi-Client Ring",
                            subtitle = "6-client HD fallback",
                            selected = settings.streamEngine == StreamEngine.MULTI_CLIENT_RING,
                            onClick = { onSelectStreamEngine(StreamEngine.MULTI_CLIENT_RING) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.HighQuality, tint = Color(0xFF8B5CF6))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Default Video Quality",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White
                            )
                            Text(
                                text = "Preferred resolution on video start",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(360, 480, 720, 1080).forEach { q ->
                            LiquidChip(
                                label = "${q}p",
                                selected = settings.preferredQualityHeight == q,
                                onClick = { onSelectQuality(q) },
                                contentPadding = PaddingValues(vertical = 9.dp, horizontal = 8.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("About")
            Spacer(modifier = Modifier.height(8.dp))
            SuvoGlassSurface(
                cornerRadius = 26.dp,
                elevated = true,
                useAmbientBackdrop = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(G2SquircleShape(15.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFFF5F6D), Color(0xFFFFC371))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "PlayTube",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Built by Suvo (@inmsuvo)",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.primary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidPillButton(
                            label = "GitHub",
                            icon = Icons.Rounded.Code,
                            active = true,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/inmsuvo")))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )

                        LiquidPillButton(
                            label = "Telegram",
                            icon = Icons.AutoMirrored.Rounded.Send,
                            active = true,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/inmsuvo")))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    val palette = LocalDynamicPalette.current
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = palette.primary.copy(alpha = 0.85f),
        modifier = Modifier.padding(start = 6.dp)
    )
}

@Composable
private fun IconBadge(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ModernToggleRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon = icon, tint = iconBg)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        LiquidToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ThemeStyleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDynamicPalette.current
    LiquidListItemContainer(
        cornerRadius = 18.dp,
        elevated = selected,
        liquidStyle = LiquidStyle(pressScale = 4.dp, maxDragScale = 3.dp, damping = 0.05f, glow = true),
        onClick = onClick,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) palette.primary else Color.White.copy(alpha = 0.75f),
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) palette.primary else Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
