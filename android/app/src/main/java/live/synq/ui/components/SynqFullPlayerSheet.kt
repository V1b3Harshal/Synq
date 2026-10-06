package live.synq.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import live.synq.data.model.SduiTrack
import live.synq.ui.theme.YumaCanaryTokens
import live.synq.ui.theme.yumaBouncyClick
import live.synq.ui.theme.yumaGlassCard

enum class YumaPlayerTab {
    COVER,
    LYRICS,
    QUEUE,
    EQUALIZER
}

data class YumaLyricLine(
    val timestampMs: Long,
    val text: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SynqFullPlayerSheet(
    track: SduiTrack?,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    audioTier: String,
    queue: List<SduiTrack> = emptyList(),
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onDismiss: () -> Unit,
    onSelectQueueTrack: (SduiTrack) -> Unit = {}
) {
    if (track == null) return

    var activeTab by remember { mutableStateOf(YumaPlayerTab.COVER) }
    var isLiked by remember { mutableStateOf(false) }
    var isShuffle by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(0) } // 0: off, 1: all, 2: one
    var showOptionsMenu by remember { mutableStateOf(false) }

    // Mock karaoke lyrics
    val sampleLyrics = remember(track.id) {
        listOf(
            YumaLyricLine(0, "♫ (Intro Instrumental) ♫"),
            YumaLyricLine(4000, "I heard you're looking for a melody"),
            YumaLyricLine(8500, "Lost inside the city lights and frequencies"),
            YumaLyricLine(14000, "Every heartbeat syncs right with the bassline"),
            YumaLyricLine(19500, "No latency, we're streaming on the edge in time"),
            YumaLyricLine(25000, "Can you feel the rhythm taking over?"),
            YumaLyricLine(31000, "We're spinning in stereo, 320k sound"),
            YumaLyricLine(38000, "Higher fidelity than the world around"),
            YumaLyricLine(46000, "Never missing a beat, we are Synq'd as one")
        )
    }

    val currentLyricIndex = remember(currentPositionMs) {
        sampleLyrics.indexOfLast { it.timestampMs <= currentPositionMs }.coerceAtLeast(0)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(currentLyricIndex, activeTab) {
        if (activeTab == YumaPlayerTab.LYRICS && currentLyricIndex >= 0) {
            listState.animateScrollToItem((currentLyricIndex - 2).coerceAtLeast(0))
        }
    }

    // Yuma Fluid Background Canvas
    Box(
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
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Top Bar: Down chevron, Center Glass Tab Capsule, Options
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .yumaGlassCard(shape = CircleShape)
                        .yumaBouncyClick { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Dismiss",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // YumaCanary Floating Glass Tab Capsule
                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .yumaGlassCard(shape = RoundedCornerShape(22.dp))
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    YumaPillTabItem(
                        selected = activeTab == YumaPlayerTab.COVER,
                        icon = Icons.Rounded.Album,
                        label = "Art",
                        onClick = { activeTab = YumaPlayerTab.COVER }
                    )
                    YumaPillTabItem(
                        selected = activeTab == YumaPlayerTab.LYRICS,
                        icon = Icons.Rounded.MicExternalOn,
                        label = "Lyrics",
                        onClick = { activeTab = YumaPlayerTab.LYRICS }
                    )
                    YumaPillTabItem(
                        selected = activeTab == YumaPlayerTab.QUEUE,
                        icon = Icons.Rounded.FormatListBulleted,
                        label = "Queue",
                        onClick = { activeTab = YumaPlayerTab.QUEUE }
                    )
                    YumaPillTabItem(
                        selected = activeTab == YumaPlayerTab.EQUALIZER,
                        icon = Icons.Rounded.Equalizer,
                        label = "EQ",
                        onClick = { activeTab = YumaPlayerTab.EQUALIZER }
                    )
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .yumaGlassCard(shape = CircleShape)
                        .yumaBouncyClick { showOptionsMenu = !showOptionsMenu },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Options",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tab Content with Animated Content Transition
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when (activeTab) {
                    YumaPlayerTab.COVER -> {
                        // Artwork with subtle breathing scale & Ambient Glow
                        Box(contentAlignment = Alignment.Center) {
                            AsyncImage(
                                model = track.artworkUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(310.dp)
                                    .shadow(
                                        elevation = 36.dp,
                                        shape = RoundedCornerShape(28.dp),
                                        ambientColor = YumaCanaryTokens.BrandAccent,
                                        spotColor = YumaCanaryTokens.BrandAccent
                                    )
                                    .clip(RoundedCornerShape(28.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }

                    YumaPlayerTab.LYRICS -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(sampleLyrics) { idx, lyric ->
                                val isCurrent = idx == currentLyricIndex
                                val isPast = idx < currentLyricIndex

                                Text(
                                    text = lyric.text,
                                    fontSize = if (isCurrent) 23.sp else 16.sp,
                                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = when {
                                        isCurrent -> YumaCanaryTokens.BrandAccent
                                        isPast -> Color(0xFFE2E8F0)
                                        else -> Color(0x44FFFFFF)
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSeek(lyric.timestampMs) }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    YumaPlayerTab.QUEUE -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "NOW PLAYING & UP NEXT",
                                color = YumaCanaryTokens.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                            if (queue.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Continuous Edge Radio active",
                                        color = YumaCanaryTokens.TextTertiary,
                                        fontSize = 13.sp
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    itemsIndexed(queue) { _, qTrack ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .yumaGlassCard(shape = RoundedCornerShape(14.dp))
                                                .yumaBouncyClick { onSelectQueueTrack(qTrack) }
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = qTrack.artworkUrl,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(10.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = qTrack.title,
                                                    color = Color.White,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = qTrack.artist,
                                                    color = YumaCanaryTokens.TextSecondary,
                                                    fontSize = 12.sp,
                                                    maxLines = 1
                                                )
                                            }
                                            Icon(
                                                Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = YumaCanaryTokens.BrandAccent,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    YumaPlayerTab.EQUALIZER -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "STUDIO MASTER EQUALIZER",
                                color = YumaCanaryTokens.BrandAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                val bands = listOf("60Hz", "230Hz", "910Hz", "4kHz", "14kHz")
                                val heights = listOf(0.72f, 0.45f, 0.88f, 0.64f, 0.78f)
                                bands.forEachIndexed { i, band ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .width(18.dp)
                                                .height((heights[i] * 130).dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(YumaCanaryTokens.BrandAccent)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(text = band, color = Color.White, fontSize = 10.sp)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                text = "Sonic Pitch-Neutral Dynamic Warping Enabled",
                                color = YumaCanaryTokens.TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Track Details Card (Glassmorphic)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .yumaGlassCard(shape = RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Text(
                        text = track.artist,
                        color = YumaCanaryTokens.TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .yumaBouncyClick { isLiked = !isLiked },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) Color(0xFFFF4081) else Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (audioTier.contains("320K")) Color(0xFF1B3D23) else Color(0xFF262C36))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (audioTier.contains("320K")) "320K HQ" else "160K",
                        color = if (audioTier.contains("320K")) YumaCanaryTokens.BrandAccent else Color.LightGray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Seek Scrubber
            val progress = if (durationMs > 0) (currentPositionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            Slider(
                value = progress,
                onValueChange = { frac -> onSeek((frac * durationMs).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = YumaCanaryTokens.BrandAccent,
                    inactiveTrackColor = Color(0xFF22262E)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatMs(currentPositionMs),
                    color = YumaCanaryTokens.TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = formatMs(durationMs),
                    color = YumaCanaryTokens.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // YumaCanary Capsule Controls (Bouncy spring icons)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .yumaGlassCard(shape = CircleShape)
                        .yumaBouncyClick { isShuffle = !isShuffle },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffle) YumaCanaryTokens.BrandAccent else YumaCanaryTokens.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .yumaGlassCard(shape = CircleShape)
                        .yumaBouncyClick(onClick = onSkipPrev),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Primary Play/Pause Button
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .yumaBouncyClick(pressedScale = 0.88f, onClick = onPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .yumaGlassCard(shape = CircleShape)
                        .yumaBouncyClick(onClick = onSkipNext),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .yumaGlassCard(shape = CircleShape)
                        .yumaBouncyClick { repeatMode = (repeatMode + 1) % 3 },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (repeatMode) {
                            1 -> Icons.Rounded.Repeat
                            2 -> Icons.Rounded.RepeatOne
                            else -> Icons.Rounded.Repeat
                        },
                        contentDescription = "Repeat",
                        tint = if (repeatMode > 0) YumaCanaryTokens.BrandAccent else YumaCanaryTokens.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Yuma Options Dropdown / Dialog
        if (showOptionsMenu) {
            AlertDialog(
                onDismissRequest = { showOptionsMenu = false },
                containerColor = Color(0xFF161A22),
                shape = RoundedCornerShape(20.dp),
                title = {
                    Text("Track Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Active Stream: $audioTier", color = YumaCanaryTokens.BrandAccent, fontSize = 13.sp)
                        Text("Codec: 320 kbps AAC / 160 kbps Opus", color = YumaCanaryTokens.TextSecondary, fontSize = 12.sp)
                        Text("Host: Cloudflare Workers Hibernation DO", color = YumaCanaryTokens.TextSecondary, fontSize = 12.sp)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showOptionsMenu = false }) {
                        Text("Close", color = YumaCanaryTokens.BrandAccent, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}

@Composable
private fun YumaPillTabItem(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) YumaCanaryTokens.BrandAccent else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "pillTabColor"
    )

    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(bgColor)
            .yumaBouncyClick(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.Black else Color.White,
                modifier = Modifier.size(16.dp)
            )
            if (selected) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    color = Color.Black,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}
