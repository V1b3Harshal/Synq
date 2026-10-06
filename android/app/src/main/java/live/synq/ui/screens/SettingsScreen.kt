package live.synq.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import live.synq.ui.theme.YumaCanaryTokens
import live.synq.ui.theme.yumaBouncyClick
import live.synq.ui.theme.yumaGlassCard

/**
 * YumaCanary Glassmorphic Settings Screen
 * Complete settings suite with categorized spring expandable tiles.
 */
@Composable
fun SettingsScreen(
    currentAudioTier: String,
    onAudioTierChange: (String) -> Unit,
    edgeLatencyMs: Long,
    onReconnectEdge: () -> Unit
) {
    var isAudioQualityExpanded by remember { mutableStateOf(false) }
    var isCloudflareExpanded by remember { mutableStateOf(false) }
    var isCacheExpanded by remember { mutableStateOf(false) }

    var pitchNeutralSpeedWarp by remember { mutableStateOf(true) }
    var autoFallbackTier2 by remember { mutableStateOf(true) }
    var backgroundPlayback by remember { mutableStateOf(true) }
    var karaokeVocalSuppression by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        YumaCanaryTokens.BackgroundTop,
                        YumaCanaryTokens.BackgroundMid,
                        YumaCanaryTokens.BackgroundBottom
                    )
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Settings",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .yumaGlassCard(shape = RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(YumaCanaryTokens.BrandAccent)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Edge: ${if (edgeLatencyMs > 0) "${edgeLatencyMs}ms" else "Online"}",
                        color = YumaCanaryTokens.BrandAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 120.dp)
        ) {
            // Audio Streaming Engine
            item {
                YumaSectionTitle("AUDIO STREAMING ENGINE")
                YumaGlassCardGroup {
                    YumaSettingsGroupItem(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Audio Stream Quality",
                        subtitle = if (currentAudioTier.contains("320K")) "Tier 1: 320 kbps AAC (High-Fidelity Studio)" else "Tier 2: 160 kbps Opus (InnerTube Direct)",
                        trailingBadge = if (currentAudioTier.contains("320K")) "320K HQ" else "160K",
                        onClick = { isAudioQualityExpanded = !isAudioQualityExpanded }
                    )

                    AnimatedVisibility(
                        visible = isAudioQualityExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 0.5.dp)
                            YumaOptionRow(
                                title = "Tier 1: 320 kbps AAC / MP4 (JioSaavn HQ)",
                                description = "Studio master bitrate decrypted on Cloudflare Edge",
                                selected = currentAudioTier == "TIER_1_320K",
                                onSelect = {
                                    onAudioTierChange("TIER_1_320K")
                                    isAudioQualityExpanded = false
                                }
                            )
                            YumaOptionRow(
                                title = "Tier 2: 160 kbps Opus (YouTube Direct)",
                                description = "Ultra-fast low-latency stream for mobile data",
                                selected = currentAudioTier == "TIER_2_OPUS_160K",
                                onSelect = {
                                    onAudioTierChange("TIER_2_OPUS_160K")
                                    isAudioQualityExpanded = false
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 0.5.dp)

                    YumaSettingsSwitchItem(
                        icon = Icons.Rounded.Speed,
                        title = "Sonic Pitch-Neutral Speed Warping",
                        subtitle = "Smooth clock drift correction (0.98x - 1.02x) without pitch shifts",
                        checked = pitchNeutralSpeedWarp,
                        onCheckedChange = { pitchNeutralSpeedWarp = it }
                    )

                    HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 0.5.dp)

                    YumaSettingsSwitchItem(
                        icon = Icons.Rounded.Sync,
                        title = "Auto Multi-Source Fallback",
                        subtitle = "Seamlessly switch to Tier 2 Opus if 320kbps CDN times out",
                        checked = autoFallbackTier2,
                        onCheckedChange = { autoFallbackTier2 = it }
                    )
                }
            }

            // Edge Jam Sync
            item {
                YumaSectionTitle("EDGE JAM SYNCHRONIZATION")
                YumaGlassCardGroup {
                    YumaSettingsGroupItem(
                        icon = Icons.Rounded.CloudSync,
                        title = "Edge Durable Object Cluster",
                        subtitle = "synq-edge.anne2356.workers.dev",
                        trailingBadge = "Active",
                        onClick = { isCloudflareExpanded = !isCloudflareExpanded }
                    )

                    AnimatedVisibility(
                        visible = isCloudflareExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Cloudflare Workers Edge Hub",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Durable Object WebSocket Hibernation manages clock authority and broadcast dispatch with 0ms host wakeups.",
                                color = YumaCanaryTokens.TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(YumaCanaryTokens.BrandAccent)
                                    .yumaBouncyClick(onClick = onReconnectEdge),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Recalibrate Edge SNTP Clock", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 0.5.dp)

                    YumaSettingsSwitchItem(
                        icon = Icons.Rounded.PlayCircle,
                        title = "Persistent Background Playback",
                        subtitle = "Keep music playing when screen is locked via Media3 Service",
                        checked = backgroundPlayback,
                        onCheckedChange = { backgroundPlayback = it }
                    )
                }
            }

            // Lyrics & Karaoke
            item {
                YumaSectionTitle("LYRICS & KARAOKE ENGINE")
                YumaGlassCardGroup {
                    YumaSettingsSwitchItem(
                        icon = Icons.Rounded.MicExternalOn,
                        title = "Velune Syllable Synced Karaoke",
                        subtitle = "Live LRC timestamp tracking with ambient artwork glow",
                        checked = true,
                        onCheckedChange = {}
                    )

                    HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 0.5.dp)

                    YumaSettingsSwitchItem(
                        icon = Icons.Rounded.SurroundSound,
                        title = "Experimental Vocal Filter",
                        subtitle = "Center-channel vocal suppression for live karaoke mode",
                        checked = karaokeVocalSuppression,
                        onCheckedChange = { karaokeVocalSuppression = it }
                    )
                }
            }

            // Cache & Storage
            item {
                YumaSectionTitle("STORAGE & CACHE")
                YumaGlassCardGroup {
                    YumaSettingsGroupItem(
                        icon = Icons.Rounded.Storage,
                        title = "Media & Artwork Cache",
                        subtitle = "24.6 MB stored / Auto-purges after 7 days",
                        trailingBadge = "Clear",
                        onClick = { isCacheExpanded = !isCacheExpanded }
                    )

                    AnimatedVisibility(
                        visible = isCacheExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "ExoPlayer LRU Cache: 22.4 MB\nCoil Artwork Thumbnails: 2.2 MB",
                                color = YumaCanaryTokens.TextSecondary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x33FF5252))
                                    .yumaBouncyClick { isCacheExpanded = false }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Purge Audio Cache", color = Color(0xFFFF5252), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // About Synq
            item {
                YumaSectionTitle("ABOUT SYNQ")
                YumaGlassCardGroup {
                    YumaSettingsGroupItem(
                        icon = Icons.Rounded.Info,
                        title = "Synq Architecture",
                        subtitle = "Version 1.0.0 (Canary) • Engine: Antigravity Edge",
                        trailingBadge = "v1.0.0",
                        onClick = {}
                    )
                    HorizontalDivider(color = Color(0x1FFFFFFF), thickness = 0.5.dp)
                    YumaSettingsGroupItem(
                        icon = Icons.Rounded.Code,
                        title = "GitHub Repository",
                        subtitle = "https://github.com/V1b3Harshal/Synq",
                        trailingBadge = "GitHub",
                        onClick = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun YumaSectionTitle(title: String) {
    Text(
        text = title,
        color = YumaCanaryTokens.TextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun YumaGlassCardGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .yumaGlassCard(shape = RoundedCornerShape(18.dp)),
        content = content
    )
}

@Composable
private fun YumaSettingsGroupItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingBadge: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .yumaBouncyClick(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x22FFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = YumaCanaryTokens.BrandAccent,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = YumaCanaryTokens.TextSecondary, fontSize = 12.sp, maxLines = 2)
        }

        if (trailingBadge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x2000E676))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = trailingBadge,
                    color = YumaCanaryTokens.BrandAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun YumaSettingsSwitchItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x22FFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = YumaCanaryTokens.BrandAccent,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = YumaCanaryTokens.TextSecondary, fontSize = 12.sp, maxLines = 2)
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = YumaCanaryTokens.BrandAccent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0x33FFFFFF)
            )
        )
    }
}

@Composable
private fun YumaOptionRow(
    title: String,
    description: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onSelect)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(
                selectedColor = YumaCanaryTokens.BrandAccent,
                unselectedColor = Color(0x44FFFFFF)
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                color = if (selected) YumaCanaryTokens.BrandAccent else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                color = YumaCanaryTokens.TextSecondary,
                fontSize = 11.sp
            )
        }
    }
}
