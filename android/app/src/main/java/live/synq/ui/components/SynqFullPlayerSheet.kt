package live.synq.ui.components

import androidx.compose.animation.*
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import live.synq.data.model.SduiTrack

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

enum class PlayerTab {
    ALBUM_ART,
    LYRICS,
    QUEUE,
    EQUALIZER
}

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

    var activeTab by remember { mutableStateOf(PlayerTab.ALBUM_ART) }
    var isLiked by remember { mutableStateOf(false) }
    var isShuffle by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(0) } // 0: off, 1: all, 2: one
    var showMoreMenu by remember { mutableStateOf(false) }

    // Mock karaoke lyrics parsed from track duration
    val sampleLyrics = remember(track.id) {
        listOf(
            LyricLine(0, "♫ (Intro Instrumental) ♫"),
            LyricLine(4000, "I heard you're looking for a melody"),
            LyricLine(8500, "Lost inside the city lights and frequencies"),
            LyricLine(14000, "Every heartbeat syncs right with the bassline"),
            LyricLine(19500, "No latency, we're streaming on the edge in time"),
            LyricLine(25000, "Can you feel the rhythm taking over?"),
            LyricLine(31000, "We're spinning in stereo, 320k sound"),
            LyricLine(38000, "Higher fidelity than the world around"),
            LyricLine(46000, "Never missing a beat, we are Synq'd as one")
        )
    }

    val currentLyricIndex = remember(currentPositionMs) {
        sampleLyrics.indexOfLast { it.timestampMs <= currentPositionMs }.coerceAtLeast(0)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(currentLyricIndex, activeTab) {
        if (activeTab == PlayerTab.LYRICS && currentLyricIndex >= 0) {
            listState.animateScrollToItem((currentLyricIndex - 2).coerceAtLeast(0))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1B263B),
                        Color(0xFF0F1115),
                        Color(0xFF07080A)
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
            // Top Navigation & Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Mode Selector Tabs (Cover, Lyrics, Queue, EQ)
                Surface(
                    color = Color(0x33FFFFFF),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        TabPill(
                            selected = activeTab == PlayerTab.ALBUM_ART,
                            icon = Icons.Rounded.Album,
                            onClick = { activeTab = PlayerTab.ALBUM_ART }
                        )
                        TabPill(
                            selected = activeTab == PlayerTab.LYRICS,
                            icon = Icons.Rounded.MicExternalOn,
                            onClick = { activeTab = PlayerTab.LYRICS }
                        )
                        TabPill(
                            selected = activeTab == PlayerTab.QUEUE,
                            icon = Icons.Rounded.QueueMusic,
                            onClick = { activeTab = PlayerTab.QUEUE }
                        )
                        TabPill(
                            selected = activeTab == PlayerTab.EQUALIZER,
                            icon = Icons.Rounded.Equalizer,
                            onClick = { activeTab = PlayerTab.EQUALIZER }
                        )
                    }
                }

                Box {
                    IconButton(onClick = { showMoreMenu = !showMoreMenu }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More Options",
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        modifier = Modifier.background(Color(0xFF1E232E))
                    ) {
                        DropdownMenuItem(
                            text = { Text("Audio: $audioTier", color = Color.White) },
                            leadingIcon = { Icon(Icons.Rounded.HighQuality, null, tint = Color(0xFF00E676)) },
                            onClick = { showMoreMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Start Jam Room", color = Color.White) },
                            leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, tint = Color(0xFF00E676)) },
                            onClick = { showMoreMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("View Artist", color = Color.White) },
                            leadingIcon = { Icon(Icons.Rounded.Person, null, tint = Color.LightGray) },
                            onClick = { showMoreMenu = false }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Display Area based on activeTab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when (activeTab) {
                    PlayerTab.ALBUM_ART -> {
                        // High-res Album Art with Ambient Drop Shadow
                        Box(contentAlignment = Alignment.Center) {
                            AsyncImage(
                                model = track.artworkUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .size(310.dp)
                                    .shadow(
                                        elevation = 32.dp,
                                        shape = RoundedCornerShape(24.dp),
                                        ambientColor = Color(0xFF00E676),
                                        spotColor = Color(0xFF00E676)
                                    )
                                    .clip(RoundedCornerShape(24.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }

                    PlayerTab.LYRICS -> {
                        // Velune-style Syllable Synced Karaoke Lyrics
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            itemsIndexed(sampleLyrics) { idx, lyric ->
                                val isCurrent = idx == currentLyricIndex
                                val isPast = idx < currentLyricIndex

                                Text(
                                    text = lyric.text,
                                    fontSize = if (isCurrent) 22.sp else 16.sp,
                                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = when {
                                        isCurrent -> Color(0xFF00E676)
                                        isPast -> Color(0xFFE0E0E0)
                                        else -> Color(0x55FFFFFF)
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSeek(lyric.timestampMs) }
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    PlayerTab.QUEUE -> {
                        // Up Next / Interactive Queue List
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = "UP NEXT IN QUEUE",
                                color = Color(0xFF88909D),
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
                                        text = "Playing current track • Autoplay active",
                                        color = Color(0xFF707884),
                                        fontSize = 13.sp
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    itemsIndexed(queue) { _, qTrack ->
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onSelectQueueTrack(qTrack) },
                                            color = Color(0x22FFFFFF)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                AsyncImage(
                                                    model = qTrack.artworkUrl,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(8.dp)),
                                                    contentScale = ContentScale.Crop
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = qTrack.title,
                                                        color = Color.White,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = qTrack.artist,
                                                        color = Color(0xFF88909D),
                                                        fontSize = 11.sp,
                                                        maxLines = 1
                                                    )
                                                }
                                                Icon(
                                                    Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color(0xFF00E676),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PlayerTab.EQUALIZER -> {
                        // Graphic Studio Equalizer Mockup
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "STUDIO HARDWARE EQUALIZER",
                                color = Color(0xFF00E676),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                val bands = listOf("60Hz", "230Hz", "910Hz", "4kHz", "14kHz")
                                val heights = listOf(0.7f, 0.4f, 0.85f, 0.6f, 0.75f)
                                bands.forEachIndexed { i, band ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .width(16.dp)
                                                .height((heights[i] * 120).dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFF00E676))
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(text = band, color = Color.White, fontSize = 10.sp)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                text = "Sonic Pitch-Neutral Master Mode Active",
                                color = Color(0xFF88909D),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Metadata Row: Title, Artist, Like & Audio Tier
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Text(
                        text = track.artist,
                        color = Color(0xFF9098A4),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = { isLiked = !isLiked }) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) Color(0xFFFF4081) else Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Surface(
                    color = if (audioTier.contains("320K")) Color(0xFF1B3D23) else Color(0xFF262C36),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (audioTier.contains("320K")) "320K HQ" else "160K",
                        color = if (audioTier.contains("320K")) Color(0xFF00E676) else Color.LightGray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Playback Seek Slider & Timestamp labels
            val progress = if (durationMs > 0) (currentPositionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            Slider(
                value = progress,
                onValueChange = { frac ->
                    onSeek((frac * durationMs).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color(0xFF00E676),
                    inactiveTrackColor = Color(0xFF2A2E35)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatMs(currentPositionMs),
                    color = Color(0xFF888888),
                    fontSize = 12.sp
                )
                Text(
                    text = formatMs(durationMs),
                    color = Color(0xFF888888),
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Playback Control Buttons (Shuffle, Prev, Play/Pause, Next, Repeat)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { isShuffle = !isShuffle }) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffle) Color(0xFF00E676) else Color(0xFF6B7280),
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onSkipPrev,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(
                    onClick = onPlayPause,
                    modifier = Modifier
                        .size(68.dp)
                        .background(Color.White, CircleShape)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                IconButton(onClick = { repeatMode = (repeatMode + 1) % 3 }) {
                    Icon(
                        imageVector = when (repeatMode) {
                            1 -> Icons.Rounded.Repeat
                            2 -> Icons.Rounded.RepeatOne
                            else -> Icons.Rounded.Repeat
                        },
                        contentDescription = "Repeat",
                        tint = if (repeatMode > 0) Color(0xFF00E676) else Color(0xFF6B7280),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TabPill(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = if (selected) Color(0xFF00E676) else Color.Transparent
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.Black else Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}
