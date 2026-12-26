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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import com.suvo.playtube.ui.theme.LiquidIconButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.runtime.rememberCoroutineScope
import com.suvo.playtube.ui.theme.LocalOverlayHost
import kotlinx.coroutines.launch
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ViewCompact
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.ui.text.style.TextOverflow
import com.suvo.playtube.data.model.ListItemDensity
import com.suvo.playtube.data.model.SpatialAudioMode
import com.suvo.playtube.player.SuvoHeadphoneProfiles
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

enum class SettingsCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
) {
    APPEARANCE("Appearance & Glass", "Theme style, blur, accent, Beat Sync", Icons.Rounded.AutoAwesome, Color(0xFF8B5CF6)),
    PLAYBACK("Playback & Quality", "Background play, SponsorBlock, quality, DNS", Icons.Rounded.PlayArrow, Color(0xFF10B981)),
    LAYOUT("List & Card Layout", "Bottom bar, glass cards, density, badges", Icons.Rounded.ViewCompact, Color(0xFFF59E0B)),
    AUDIO("Pro Audio & Captions", "Spatial DSP, AutoEq, silence skip, CC", Icons.Rounded.SurroundSound, Color(0xFF00C2FF)),
    HOME_FEED("Home Feed Sections", "Following, Quick Picks, For You, Spotify Mix", Icons.Rounded.Home, Color(0xFFF43F5E)),
    DATA_ABOUT("Backup & About", "Export/restore JSON, links & version", Icons.Rounded.Backup, Color(0xFF6366F1))
}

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
    onToggleReturnYouTubeDislike: (Boolean) -> Unit = {},
    onToggleAmoledBlack: (Boolean) -> Unit = {},
    onSelectCustomAccent: (String) -> Unit = {},
    onToggleCompactNavOnScroll: (Boolean) -> Unit = {},
    onToggleShowHomeFollowing: (Boolean) -> Unit = {},
    onToggleShowHomeQuickPicks: (Boolean) -> Unit = {},
    onToggleShowHomeForYou: (Boolean) -> Unit = {},
    onToggleShowHomeSpotifyMix: (Boolean) -> Unit = {},
    onSelectWifiQuality: (Int) -> Unit = {},
    onSelectMobileQuality: (Int) -> Unit = {},
    onToggleDeArrow: (Boolean) -> Unit = {},
    onToggleVocalRemover: (Boolean) -> Unit = {},
    onSelectCrossfade: (Int) -> Unit = {},
    onSelectSeekInterval: (Int) -> Unit = {},
    onToggleCloudflareDns: (Boolean) -> Unit = {},
    onToggleFloatingBottomNav: (Boolean) -> Unit = {},
    onSelectCardCornerRadius: (Int) -> Unit = {},
    onSelectListItemDensity: (ListItemDensity) -> Unit = {},
    onToggleShowChannelAvatars: (Boolean) -> Unit = {},
    onToggleShowViewCounts: (Boolean) -> Unit = {},
    onToggleShowDurationBadges: (Boolean) -> Unit = {},
    onToggleShowGlassOnListItems: (Boolean) -> Unit = {},
    onSelectSpatialAudioMode: (SpatialAudioMode) -> Unit = {},
    onSelectHeadphoneProfile: (String) -> Unit = {},
    onToggleSkipSilence: (Boolean) -> Unit = {},
    onToggleCaptionsEnabled: (Boolean) -> Unit = {},
    onToggleAutoplayEnabled: (Boolean) -> Unit = {},
    onExportBackup: suspend () -> String = { "" },
    onImportBackup: suspend (String) -> Boolean = { false },
    activeCategory: SettingsCategory? = null,
    onSelectCategory: ((SettingsCategory?) -> Unit)? = null
) {
    val overlayHost = LocalOverlayHost.current
    val scope = rememberCoroutineScope()
    val palette = LocalDynamicPalette.current
    val context = LocalContext.current
    var localCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    val currentCategory = if (onSelectCategory != null) activeCategory else localCategory
    val setCategory: (SettingsCategory?) -> Unit = { cat ->
        if (onSelectCategory != null) onSelectCategory(cat) else localCategory = cat
    }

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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            if (currentCategory == null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Customize PlayTube, playback & audio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiquidIconButton(onClick = { setCategory(null) }, size = 40.dp) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = currentCategory.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = currentCategory.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (currentCategory == null) {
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsCategory.entries.forEach { cat ->
                        LiquidListItemContainer(
                            cornerRadius = 20.dp,
                            liquidStyle = LiquidStyle(pressScale = 3.dp, maxDragScale = 3.dp),
                            onClick = { setCategory(cat) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconBadge(icon = cat.icon, tint = cat.tint)
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = cat.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (currentCategory == SettingsCategory.APPEARANCE) item {
            SettingsSectionLabel("Appearance")
            Spacer(modifier = Modifier.height(8.dp))
            SuvoGlassSurface(
                cornerRadius = 26.dp,
                useAmbientBackdrop = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeStyleCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Liquid Glass",
                            subtitle = "Optical refraction",
                            selected = settings.uiThemeStyle == UiThemeStyle.LIQUID_GLASS,
                            onClick = { onSelectUiStyle(UiThemeStyle.LIQUID_GLASS) },
                            modifier = Modifier.width(142.dp)
                        )
                        ThemeStyleCard(
                            icon = Icons.Rounded.Palette,
                            title = "Material 3",
                            subtitle = "Dynamic tonal",
                            selected = settings.uiThemeStyle == UiThemeStyle.MATERIAL_COMPOSE,
                            onClick = { onSelectUiStyle(UiThemeStyle.MATERIAL_COMPOSE) },
                            modifier = Modifier.width(142.dp)
                        )
                        ThemeStyleCard(
                            icon = Icons.Rounded.Contrast,
                            title = "AMOLED",
                            subtitle = "Pure OLED minimal",
                            selected = settings.uiThemeStyle == UiThemeStyle.AMOLED_MINIMAL,
                            onClick = { onSelectUiStyle(UiThemeStyle.AMOLED_MINIMAL) },
                            modifier = Modifier.width(142.dp)
                        )
                        ThemeStyleCard(
                            icon = Icons.Rounded.ElectricBolt,
                            title = "Neon Cyber",
                            subtitle = "Cyan & magenta",
                            selected = settings.uiThemeStyle == UiThemeStyle.NEON_CYBER,
                            onClick = { onSelectUiStyle(UiThemeStyle.NEON_CYBER) },
                            modifier = Modifier.width(142.dp)
                        )
                        ThemeStyleCard(
                            icon = Icons.Rounded.Tv,
                            title = "Classic Tube",
                            subtitle = "Clean cinema dark",
                            selected = settings.uiThemeStyle == UiThemeStyle.CLASSIC_TUBE,
                            onClick = { onSelectUiStyle(UiThemeStyle.CLASSIC_TUBE) },
                            modifier = Modifier.width(142.dp)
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

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.DarkMode,
                        iconBg = Color(0xFF1F2937),
                        title = "Pure AMOLED Black",
                        subtitle = "True #000000 OLED background across the app",
                        checked = settings.amoledBlackEnabled,
                        onCheckedChange = onToggleAmoledBlack
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.SwapVert,
                        iconBg = Color(0xFF0EA5E9),
                        title = "Compact Bottom Nav on Scroll",
                        subtitle = "Shrink floating nav pill smoothly while scrolling",
                        checked = settings.compactNavOnScroll,
                        onCheckedChange = onToggleCompactNavOnScroll
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Accent Color",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Auto follows video thumbnail, or pick a fixed accent",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val swatches = listOf(
                            "" to palette.primary,
                            "#EAC16C" to Color(0xFFEAC16C),
                            "#EF4444" to Color(0xFFEF4444),
                            "#3B82F6" to Color(0xFF3B82F6),
                            "#10B981" to Color(0xFF10B981),
                            "#A855F7" to Color(0xFFA855F7),
                            "#EC4899" to Color(0xFFEC4899),
                            "#06B6D4" to Color(0xFF06B6D4)
                        )
                        swatches.forEach { (hex, col) ->
                            val selected = settings.customAccentHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 34.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(if (hex.isBlank()) Color.White.copy(alpha = 0.14f) else col)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectCustomAccent(hex) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (hex.isBlank()) {
                                    Text("A", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (currentCategory == SettingsCategory.PLAYBACK) item {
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

                    ModernToggleRow(
                        icon = Icons.Rounded.AutoFixHigh,
                        iconBg = Color(0xFF6366F1),
                        title = "DeArrow Clean Titles",
                        subtitle = "Replace clickbait titles with community clean titles",
                        checked = settings.deArrowEnabled,
                        onCheckedChange = onToggleDeArrow
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.RecordVoiceOver,
                        iconBg = Color(0xFFEC4899),
                        title = "Karaoke Vocal Remover",
                        subtitle = "Real-time on-device vocal reduction (bass preserved)",
                        checked = settings.vocalRemoverEnabled,
                        onCheckedChange = onToggleVocalRemover
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.Dns,
                        iconBg = Color(0xFFF97316),
                        title = "Cloudflare DNS (1.1.1.1)",
                        subtitle = "Use DNS-over-HTTPS when ISP throttles YouTube",
                        checked = settings.cloudflareDnsEnabled,
                        onCheckedChange = onToggleCloudflareDns
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.Shuffle, tint = Color(0xFF14B8A6))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Track Crossfade", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium), color = Color.White)
                            Text("Smooth fade between consecutive tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 2, 4, 6, 8).forEach { sec ->
                            LiquidChip(
                                label = if (sec == 0) "Off" else "${sec}s",
                                selected = settings.crossfadeSeconds == sec,
                                onClick = { onSelectCrossfade(sec) },
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.Forward10, tint = Color(0xFF38BDF8))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Double-Tap Seek Interval", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium), color = Color.White)
                            Text("Seconds skipped on double-tap & seek buttons", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 30).forEach { sec ->
                            LiquidChip(
                                label = "${sec}s",
                                selected = settings.seekIntervalSeconds == sec,
                                onClick = { onSelectSeekInterval(sec) },
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.Wifi, tint = Color(0xFF22C55E))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Wi-Fi Video Quality", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium), color = Color.White)
                            Text("Auto-selected on Wi-Fi networks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(480, 720, 1080, 2160).forEach { q ->
                            LiquidChip(
                                label = if (q == 2160) "4K" else "${q}p",
                                selected = settings.preferredWifiQualityHeight == q,
                                onClick = { onSelectWifiQuality(q) },
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.SignalCellularAlt, tint = Color(0xFFF59E0B))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Mobile Data Video Quality", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium), color = Color.White)
                            Text("Saves data on cellular connections", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(360, 480, 720, 1080).forEach { q ->
                            LiquidChip(
                                label = "${q}p",
                                selected = settings.preferredMobileQualityHeight == q,
                                onClick = { onSelectMobileQuality(q) },
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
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

        if (currentCategory == SettingsCategory.LAYOUT) item {
            SettingsSectionLabel("List & Card Customization")
            Spacer(modifier = Modifier.height(8.dp))
            SuvoGlassSurface(
                cornerRadius = 26.dp,
                useAmbientBackdrop = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ModernToggleRow(
                        icon = Icons.Rounded.SwapVert,
                        iconBg = Color(0xFF00C2FF),
                        title = "Floating Bottom Bar",
                        subtitle = "ON: Floating capsule • OFF: Docked full-width bar",
                        checked = settings.floatingBottomNav,
                        onCheckedChange = onToggleFloatingBottomNav
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        iconBg = Color(0xFF8B5CF6),
                        title = "Glass on List Items",
                        subtitle = "Apply glass card styling to video rows & grid cards",
                        checked = settings.showGlassOnListItems,
                        onCheckedChange = onToggleShowGlassOnListItems
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.RoundedCorner, tint = Color(0xFFF59E0B))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Card Corner Radius",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White
                            )
                            Text(
                                text = "Applies to video cards, list rows & panels",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10 to "Sharp", 20 to "Balanced", 28 to "Rounded").forEach { (dpVal, lbl) ->
                            LiquidPillButton(
                                label = lbl,
                                active = settings.cardCornerRadiusDp == dpVal,
                                cornerRadius = 14.dp,
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
                                onClick = { onSelectCardCornerRadius(dpVal) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.ViewCompact, tint = Color(0xFF10B981))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "List Item Density",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White
                            )
                            Text(
                                text = "Adjust spacing and padding of video rows",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ListItemDensity.COMPACT to "Compact",
                            ListItemDensity.COMFORTABLE to "Balanced",
                            ListItemDensity.SPACIOUS to "Spacious"
                        ).forEach { (density, lbl) ->
                            LiquidPillButton(
                                label = lbl,
                                active = settings.listItemDensity == density,
                                cornerRadius = 14.dp,
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
                                onClick = { onSelectListItemDensity(density) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.AccountCircle,
                        iconBg = Color(0xFFEC4899),
                        title = "Show Channel Avatars",
                        subtitle = "Display creator profile pictures on video cards",
                        checked = settings.showChannelAvatars,
                        onCheckedChange = onToggleShowChannelAvatars
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.Visibility,
                        iconBg = Color(0xFF6366F1),
                        title = "Show View Counts",
                        subtitle = "Display view count & upload date metadata on cards",
                        checked = settings.showViewCounts,
                        onCheckedChange = onToggleShowViewCounts
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.HighQuality,
                        iconBg = Color(0xFF14B8A6),
                        title = "Show Duration Badges",
                        subtitle = "Display video length badges on thumbnails",
                        checked = settings.showDurationBadges,
                        onCheckedChange = onToggleShowDurationBadges
                    )
                }
            }
        }

        if (currentCategory == SettingsCategory.AUDIO) item {
            SettingsSectionLabel("Pro Audio & Captions")
            Spacer(modifier = Modifier.height(8.dp))
            SuvoGlassSurface(
                cornerRadius = 26.dp,
                useAmbientBackdrop = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.SurroundSound, tint = Color(0xFF00E5FF))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Spatial Audio DSP",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White
                            )
                            Text(
                                text = "Haas stereo widening & virtual room acoustics",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            SpatialAudioMode.OFF to "Off",
                            SpatialAudioMode.STUDIO to "Studio",
                            SpatialAudioMode.CINEMA to "Cinema"
                        ).forEach { (mode, lbl) ->
                            LiquidPillButton(
                                label = lbl,
                                active = settings.spatialAudioMode == mode,
                                cornerRadius = 14.dp,
                                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 10.dp),
                                onClick = { onSelectSpatialAudioMode(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    val activeHp = SuvoHeadphoneProfiles.all.firstOrNull { it.id == settings.headphoneProfileId }
                        ?: SuvoHeadphoneProfiles.all.first()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                overlayHost.showSheet(
                                    title = "AutoEq Headphone Correction",
                                    scrollable = false
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "12-band Harman target compensation curve",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(340.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(SuvoHeadphoneProfiles.all.size) { idx ->
                                                val profile = SuvoHeadphoneProfiles.all[idx]
                                                val isSel = profile.id == settings.headphoneProfileId
                                                LiquidPillButton(
                                                    label = profile.name,
                                                    active = isSel,
                                                    cornerRadius = 14.dp,
                                                    contentPadding = PaddingValues(vertical = 11.dp, horizontal = 14.dp),
                                                    onClick = {
                                                        onSelectHeadphoneProfile(profile.id)
                                                        overlayHost.dismiss()
                                                    },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconBadge(icon = Icons.Rounded.Headphones, tint = Color(0xFF7C3AED))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AutoEq Headphone Profile",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White
                            )
                            Text(
                                text = activeHp.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.SkipNext,
                        iconBg = Color(0xFF22C55E),
                        title = "Skip Silence",
                        subtitle = "Automatically skip quiet gaps in podcasts & talks",
                        checked = settings.skipSilenceEnabled,
                        onCheckedChange = onToggleSkipSilence
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.PlaylistPlay,
                        iconBg = Color(0xFF3B82F6),
                        title = "Autoplay Next Video",
                        subtitle = "Automatically play the next related video when finished",
                        checked = settings.autoplayEnabled,
                        onCheckedChange = onToggleAutoplayEnabled
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.ClosedCaption,
                        iconBg = Color(0xFFEAB308),
                        title = "Default Captions (CC)",
                        subtitle = "Enable closed captions automatically when available",
                        checked = settings.captionsEnabled,
                        onCheckedChange = onToggleCaptionsEnabled
                    )
                }
            }
        }

        if (currentCategory == SettingsCategory.HOME_FEED) item {
            SettingsSectionLabel("Home Customization")
            Spacer(modifier = Modifier.height(8.dp))
            SuvoGlassSurface(
                cornerRadius = 26.dp,
                useAmbientBackdrop = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    ModernToggleRow(
                        icon = Icons.Rounded.Home,
                        iconBg = Color(0xFFF43F5E),
                        title = "Following Channels Strip",
                        subtitle = "Show subscribed creator avatars at top of Home",
                        checked = settings.showHomeFollowing,
                        onCheckedChange = onToggleShowHomeFollowing
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        iconBg = Color(0xFFF59E0B),
                        title = "Quick Picks Carousel",
                        subtitle = "Show horizontal Quick Picks hero carousel on Home",
                        checked = settings.showHomeQuickPicks,
                        onCheckedChange = onToggleShowHomeQuickPicks
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.Bolt,
                        iconBg = Color(0xFF8B5CF6),
                        title = "For You AI Rail",
                        subtitle = "Show personalized recommendations rail on Home",
                        checked = settings.showHomeForYou,
                        onCheckedChange = onToggleShowHomeForYou
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(modifier = Modifier.height(14.dp))

                    ModernToggleRow(
                        icon = Icons.Rounded.GraphicEq,
                        iconBg = Color(0xFF1DB954),
                        title = "Spotify Mix Rail",
                        subtitle = "Show imported Spotify playlist tracks on Home",
                        checked = settings.showHomeSpotifyMix,
                        onCheckedChange = onToggleShowHomeSpotifyMix
                    )
                }
            }
        }

        if (currentCategory == SettingsCategory.DATA_ABOUT) item {
            SettingsSectionLabel("Backup & Restore")
            Spacer(modifier = Modifier.height(8.dp))
            SuvoGlassSurface(
                cornerRadius = 26.dp,
                useAmbientBackdrop = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Export all PlayTube settings, theme customization & playlists as JSON to your clipboard, or restore from clipboard.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidPillButton(
                            label = "Copy Backup",
                            icon = Icons.Rounded.Backup,
                            active = true,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                            onClick = {
                                scope.launch {
                                    val json = onExportBackup()
                                    if (json.isNotBlank()) {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("PlayTube Backup", json))
                                        Toast.makeText(context, "Backup JSON copied to clipboard", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Backup export failed", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        LiquidPillButton(
                            label = "Restore JSON",
                            icon = Icons.Rounded.Restore,
                            active = false,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 12.dp),
                            onClick = {
                                scope.launch {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val raw = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                    val ok = raw.isNotBlank() && onImportBackup(raw)
                                    Toast.makeText(
                                        context,
                                        if (ok) "Backup restored successfully" else "No valid PlayTube JSON in clipboard",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (currentCategory == SettingsCategory.DATA_ABOUT) item {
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
