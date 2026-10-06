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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(
    currentAudioTier: String,
    onAudioTierChange: (String) -> Unit,
    edgeLatencyMs: Long,
    onReconnectEdge: () -> Unit
) {
    var isCloudflareExpanded by remember { mutableStateOf(false) }
    var isAudioQualityExpanded by remember { mutableStateOf(false) }
    var isJamSettingsExpanded by remember { mutableStateOf(false) }
    var isCacheExpanded by remember { mutableStateOf(false) }

    // Toggle states
    var pitchNeutralSpeedWarp by remember { mutableStateOf(true) }
    var autoFallbackTier2 by remember { mutableStateOf(true) }
    var backgroundPlayback by remember { mutableStateOf(true) }
    var karaokeVocalSuppression by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F1115))
            .padding(horizontal = 16.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Settings",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                color = Color(0xFF1B2028),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF00E676))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Edge: ${if (edgeLatencyMs > 0) "${edgeLatencyMs}ms" else "Online"}",
                        color = Color(0xFF00E676),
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
            // Section 1: Audio Pipeline & Quality
            item {
                SettingsSectionHeader("AUDIO STREAMING ENGINE")
                SettingsCard {
                    SettingsGroupItem(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Audio Stream Quality",
                        subtitle = when (currentAudioTier) {
                            "TIER_1_320K" -> "Tier 1: 320 kbps AAC (High-Fidelity Studio)"
                            "TIER_2_OPUS_160K" -> "Tier 2: 160 kbps Opus (InnerTube Fast)"
                            else -> "Auto Seamless Adaptation"
                        },
                        trailingText = if (currentAudioTier == "TIER_1_320K") "320k HQ" else "160k",
                        onClick = { isAudioQualityExpanded = !isAudioQualityExpanded }
                    )

                    AnimatedVisibility(
                        visible = isAudioQualityExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                            HorizontalDivider(color = Color(0xFF262C36), thickness = 0.5.dp)
                            QualityOptionRow(
                                label = "Tier 1: 320 kbps AAC / MP4 (JioSaavn HQ)",
                                description = "Studio master bitrate decrypted on Cloudflare Edge",
                                selected = currentAudioTier == "TIER_1_320K",
                                onSelect = {
                                    onAudioTierChange("TIER_1_320K")
                                    isAudioQualityExpanded = false
                                }
                            )
                            QualityOptionRow(
                                label = "Tier 2: 160 kbps Opus (YouTube Direct)",
                                description = "Ultra-fast low-latency stream for mobile data",
                                selected = currentAudioTier == "TIER_2_OPUS_160K",
                                onSelect = {
                                    onAudioTierChange("TIER_2_OPUS_160K")
                                    isAudioQualityExpanded = false
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFF262C36), thickness = 0.5.dp)

                    SettingsSwitchItem(
                        icon = Icons.Rounded.Speed,
                        title = "Sonic Pitch-Neutral Speed Warping",
                        subtitle = "Smooth clock drift correction (0.98x - 1.02x) without audio pitch shifts",
                        checked = pitchNeutralSpeedWarp,
                        onCheckedChange = { pitchNeutralSpeedWarp = it }
                    )

                    HorizontalDivider(color = Color(0xFF262C36), thickness = 0.5.dp)

                    SettingsSwitchItem(
                        icon = Icons.Rounded.Sync,
                        title = "Auto Multi-Source Fallback",
                        subtitle = "Seamlessly switch to Tier 2 Opus if 320kbps CDN times out",
                        checked = autoFallbackTier2,
                        onCheckedChange = { autoFallbackTier2 = it }
                    )
                }
            }

            // Section 2: Jam Session & Edge Synchronization
            item {
                SettingsSectionHeader("EDGE JAM SYNCHRONIZATION")
                SettingsCard {
                    SettingsGroupItem(
                        icon = Icons.Rounded.CloudSync,
                        title = "Edge Durable Object Cluster",
                        subtitle = "synq-edge.anne2356.workers.dev",
                        trailingText = "Connected",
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
                                color = Color(0xFF9098A4),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                            )
                            Button(
                                onClick = onReconnectEdge,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF00E676),
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Recalibrate Edge SNTP Clock", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFF262C36), thickness = 0.5.dp)

                    SettingsSwitchItem(
                        icon = Icons.Rounded.PlayCircle,
                        title = "Persistent Background Playback",
                        subtitle = "Keep music playing when screen is locked via Media3 Service",
                        checked = backgroundPlayback,
                        onCheckedChange = { backgroundPlayback = it }
                    )
                }
            }

            // Section 3: Lyrics & Karaoke
            item {
                SettingsSectionHeader("LYRICS & KARAOKE ENGINE")
                SettingsCard {
                    SettingsSwitchItem(
                        icon = Icons.Rounded.MicExternalOn,
                        title = "Velune Syllable Synced Karaoke",
                        subtitle = "Live LRC timestamp tracking with ambient artwork glow",
                        checked = true,
                        onCheckedChange = {}
                    )

                    HorizontalDivider(color = Color(0xFF262C36), thickness = 0.5.dp)

                    SettingsSwitchItem(
                        icon = Icons.Rounded.SurroundSound,
                        title = "Experimental Vocal Filter",
                        subtitle = "Center-channel vocal suppression for live karaoke mode",
                        checked = karaokeVocalSuppression,
                        onCheckedChange = { karaokeVocalSuppression = it }
                    )
                }
            }

            // Section 4: Cache & Storage
            item {
                SettingsSectionHeader("STORAGE & CACHE")
                SettingsCard {
                    SettingsGroupItem(
                        icon = Icons.Rounded.Storage,
                        title = "Media & Artwork Cache",
                        subtitle = "24.6 MB stored / Auto-purges after 7 days",
                        trailingText = "Clear",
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
                                color = Color(0xFF9098A4),
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { isCacheExpanded = false },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF5252))
                            ) {
                                Text("Purge Audio Cache", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Section 5: About & Build
            item {
                SettingsSectionHeader("ABOUT SYNQ")
                SettingsCard {
                    SettingsGroupItem(
                        icon = Icons.Rounded.Info,
                        title = "Synq Architecture",
                        subtitle = "Version 1.0.0 (Alpha Build) • Engine: Antigravity Edge",
                        trailingText = "v1.0.0",
                        onClick = {}
                    )
                    HorizontalDivider(color = Color(0xFF262C36), thickness = 0.5.dp)
                    SettingsGroupItem(
                        icon = Icons.Rounded.Code,
                        title = "GitHub Repository",
                        subtitle = "https://github.com/V1b3Harshal/Synq",
                        trailingText = "GitHub",
                        onClick = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        color = Color(0xFF707884),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF161A22),
        tonalElevation = 1.dp
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsGroupItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF1E232E)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF00E676),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = Color(0xFF88909D),
                fontSize = 12.sp,
                maxLines = 2
            )
        }

        if (trailingText != null) {
            Text(
                text = trailingText,
                color = Color(0xFF00E676),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchItem(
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
        Surface(
            modifier = Modifier.size(36.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF1E232E)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF00E676),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = Color(0xFF88909D),
                fontSize = 12.sp,
                maxLines = 2
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Color(0xFF00E676),
                uncheckedThumbColor = Color(0xFF888888),
                uncheckedTrackColor = Color(0xFF262C36)
            )
        )
    }
}

@Composable
private fun QualityOptionRow(
    label: String,
    description: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onSelect)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(
                selectedColor = Color(0xFF00E676),
                unselectedColor = Color(0xFF606670)
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                color = if (selected) Color(0xFF00E676) else Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                color = Color(0xFF7E8694),
                fontSize = 11.sp
            )
        }
    }
}
