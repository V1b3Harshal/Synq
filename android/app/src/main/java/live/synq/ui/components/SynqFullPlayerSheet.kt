package live.synq.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import live.synq.data.model.SduiTrack
import live.synq.ui.theme.YumaCanaryTokens
import live.synq.ui.theme.yumaBouncyClick
import live.synq.ui.theme.yumaGlassCard
import kotlin.math.roundToInt

data class YumaLyricLine(val timestampMs: Long, val text: String)

/**
 * Exact Yuma-Style Player Screen & Gesture Engine
 * - Horizontal swipe: Skip Next / Previous with fluid spring translation & haptic feedback
 * - Vertical drag down: Seamless dismiss/collapse back to mini player
 * - Vertical swipe up (or tap Queue): Opens sliding bottom Queue sheet
 * - Bottom Bar: [Lyrics Button] [Like Heart] [Queue Button]
 * - Ambient dynamic glow behind album cover
 * - Smooth wave scrubber & real playback controls
 */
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

    val coroutineScope = rememberCoroutineScope()

    // Screen sub-modes: MAIN, LYRICS, QUEUE
    var isLyricsOpen by remember { mutableStateOf(false) }
    var isQueueOpen by remember { mutableStateOf(false) }
    var isLiked by remember { mutableStateOf(false) }
    var isShuffle by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(0) } // 0: off, 1: all, 2: one

    // Horizontal track swipe gesture physics (OffsetX spring)
    val horizontalOffsetX = remember { Animatable(0f) }

    // Vertical drag physics for dismiss/collapse
    val verticalOffsetY = remember { Animatable(0f) }

    BackHandler {
        when {
            isQueueOpen -> isQueueOpen = false
            isLyricsOpen -> isLyricsOpen = false
            else -> onDismiss()
        }
    }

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

    val lyricsListState = rememberLazyListState()
    LaunchedEffect(currentLyricIndex, isLyricsOpen) {
        if (isLyricsOpen && currentLyricIndex >= 0) {
            lyricsListState.animateScrollToItem((currentLyricIndex - 2).coerceAtLeast(0))
        }
    }

    // Outer container with vertical draggable gesture for sheet dismissal
    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, verticalOffsetY.value.roundToInt().coerceAtLeast(0)) }
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    coroutineScope.launch {
                        verticalOffsetY.snapTo((verticalOffsetY.value + delta).coerceAtLeast(0f))
                    }
                },
                onDragStopped = { velocity ->
                    if (verticalOffsetY.value > 250f || velocity > 1200f) {
                        onDismiss()
                    } else {
                        coroutineScope.launch {
                            verticalOffsetY.animateTo(
                                0f,
                                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                            )
                        }
                    }
                }
            )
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
            .padding(horizontal = 22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Toolbar: Dismiss chevron + Playing from source + More Menu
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
                        contentDescription = "Collapse",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAYING FROM EDGE",
                        color = YumaCanaryTokens.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = if (audioTier.contains("320K")) "Studio 320 kbps Master" else "160 kbps Opus",
                        color = YumaCanaryTokens.BrandAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .yumaGlassCard(shape = CircleShape)
                        .yumaBouncyClick { /* Open details */ },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Options",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Center Artwork Card with Horizontal Swipe Track Changing Gesture
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (isLyricsOpen) {
                    // Fullscreen Karaoke Lyrics
                    LazyColumn(
                        state = lyricsListState,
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
                                fontSize = if (isCurrent) 24.sp else 16.sp,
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
                                    .yumaBouncyClick { onSeek(lyric.timestampMs) }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                    }
                } else {
                    // Album Cover with Horizontal Swipe Gesture (Left = Next, Right = Prev)
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = horizontalOffsetX.value
                                rotationZ = (horizontalOffsetX.value / 40f).coerceIn(-12f, 12f)
                            }
                            .draggable(
                                orientation = Orientation.Horizontal,
                                state = rememberDraggableState { delta ->
                                    coroutineScope.launch {
                                        horizontalOffsetX.snapTo(horizontalOffsetX.value + delta)
                                    }
                                },
                                onDragStopped = { velocity ->
                                    if (horizontalOffsetX.value < -200f || velocity < -1000f) {
                                        // Swiped left: Skip Next
                                        coroutineScope.launch {
                                            horizontalOffsetX.animateTo(-600f, tween(200))
                                            onSkipNext()
                                            horizontalOffsetX.snapTo(600f)
                                            horizontalOffsetX.animateTo(0f, spring(dampingRatio = 0.8f))
                                        }
                                    } else if (horizontalOffsetX.value > 200f || velocity > 1000f) {
                                        // Swiped right: Skip Previous
                                        coroutineScope.launch {
                                            horizontalOffsetX.animateTo(600f, tween(200))
                                            onSkipPrev()
                                            horizontalOffsetX.snapTo(-600f)
                                            horizontalOffsetX.animateTo(0f, spring(dampingRatio = 0.8f))
                                        }
                                    } else {
                                        coroutineScope.launch {
                                            horizontalOffsetX.animateTo(0f, spring(dampingRatio = 0.7f))
                                        }
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = track.artworkUrl,
                            contentDescription = track.title,
                            modifier = Modifier
                                .size(320.dp)
                                .shadow(
                                    elevation = 36.dp,
                                    shape = RoundedCornerShape(26.dp),
                                    ambientColor = YumaCanaryTokens.BrandAccent,
                                    spotColor = YumaCanaryTokens.BrandAccent
                                )
                                .clip(RoundedCornerShape(26.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Metadata Row: Marquee Title, Artist & High-Def Audio Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = track.artist,
                        color = YumaCanaryTokens.TextSecondary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (audioTier.contains("320K")) Color(0xFF1B3D23) else Color(0xFF262C36))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (audioTier.contains("320K")) "320 KBPS" else "160K OPUS",
                        color = if (audioTier.contains("320K")) YumaCanaryTokens.BrandAccent else Color.LightGray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Progress Slider & Timestamps
            val progress = if (durationMs > 0) (currentPositionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            Slider(
                value = progress,
                onValueChange = { frac -> onSeek((frac * durationMs).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = YumaCanaryTokens.BrandAccent,
                    inactiveTrackColor = Color(0xFF252A33)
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

            // Main Playback Controls: Shuffle, Prev, Big Play/Pause, Next, Repeat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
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
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .yumaBouncyClick(pressedScale = 0.88f, onClick = onPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(40.dp)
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
                        .size(46.dp)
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

            Spacer(modifier = Modifier.height(18.dp))

            // Exact Yuma Bottom Action Bar: [Lyrics] [Heart / Like] [Queue]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Lyrics Button (Toggles full karaoke view)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .yumaGlassCard(
                            shape = CircleShape,
                            backgroundColor = if (isLyricsOpen) Color(0x3500E676) else YumaCanaryTokens.GlassCardBg
                        )
                        .yumaBouncyClick { isLyricsOpen = !isLyricsOpen },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MicExternalOn,
                        contentDescription = "Lyrics",
                        tint = if (isLyricsOpen) YumaCanaryTokens.BrandAccent else Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // 2. Favorite / Like Button
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .yumaGlassCard(shape = CircleShape)
                        .yumaBouncyClick { isLiked = !isLiked },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (isLiked) Color(0xFFFF4081) else Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // 3. Queue Button (Opens Up Next sheet)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .yumaGlassCard(
                            shape = CircleShape,
                            backgroundColor = if (isQueueOpen) Color(0x3500E676) else YumaCanaryTokens.GlassCardBg
                        )
                        .yumaBouncyClick { isQueueOpen = !isQueueOpen },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Queue",
                        tint = if (isQueueOpen) YumaCanaryTokens.BrandAccent else Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Sliding Up Next Queue Sheet (Exact Yuma Style)
        if (isQueueOpen) {
            ModalBottomSheet(
                onDismissRequest = { isQueueOpen = false },
                containerColor = Color(0xF012161F),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "UP NEXT (${queue.size})",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { isQueueOpen = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (queue.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Autoplay Radio active from Cloudflare Edge",
                                color = YumaCanaryTokens.TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 450.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(queue) { _, qTrack ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .yumaGlassCard(shape = RoundedCornerShape(14.dp))
                                        .yumaBouncyClick {
                                            onSelectQueueTrack(qTrack)
                                            isQueueOpen = false
                                        }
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
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}
