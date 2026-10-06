package live.synq

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import live.synq.audio.SynqAudioController
import live.synq.data.api.SynqEdgeApi
import live.synq.data.model.SduiSection
import live.synq.data.model.SduiTrack
import live.synq.sync.SyncTrack
import live.synq.ui.components.*
import live.synq.ui.screens.JamRoomScreen
import live.synq.ui.theme.SynqTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize hardware ExoPlayer engine
        SynqAudioController.init(this)

        setContent {
            SynqTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0F1115)
                ) {
                    var selectedTab by remember { mutableStateOf(0) } // 0: Home, 1: Search, 2: Jam
                    var feedSections by remember { mutableStateOf<List<SduiSection>>(emptyList()) }
                    var isLoadingFeed by remember { mutableStateOf(true) }

                    // Search state
                    var searchQuery by remember { mutableStateOf("") }
                    var searchResults by remember { mutableStateOf<List<SduiTrack>>(emptyList()) }
                    var isSearching by remember { mutableStateOf(false) }
                    var searchJob by remember { mutableStateOf<Job?>(null) }

                    // Real Audio Player state from ExoPlayer
                    val isPlaying by SynqAudioController.isPlaying.collectAsState()
                    val playbackPositionMs by SynqAudioController.currentPositionMs.collectAsState()
                    val durationMs by SynqAudioController.durationMs.collectAsState()

                    var currentTrack by remember { mutableStateOf<SduiTrack?>(null) }
                    var currentTier by remember { mutableStateOf("TIER_1_320K") }
                    var showFullPlayer by remember { mutableStateOf(false) }
                    var syncedLyrics by remember { mutableStateOf<List<LyricLine>>(emptyList()) }

                    // Jam State
                    var isJamConnected by remember { mutableStateOf(false) }
                    var jamRoomCode by remember { mutableStateOf("SYNQ01") }

                    // Load Home SDUI feed on launch
                    LaunchedEffect(Unit) {
                        val res = SynqEdgeApi.fetchHomeFeed()
                        res.onSuccess {
                            feedSections = it.sections
                            isLoadingFeed = false
                            if (currentTrack == null && it.sections.isNotEmpty() && it.sections[0].items.isNotEmpty()) {
                                currentTrack = it.sections[0].items[0]
                            }
                        }.onFailure {
                            isLoadingFeed = false
                        }
                    }

                    // Ticking real playback progress from ExoPlayer
                    LaunchedEffect(isPlaying) {
                        while (isPlaying) {
                            delay(250)
                            SynqAudioController.updateProgress()
                        }
                    }

                    // Play track function — resolves stream via Cloudflare Edge and feeds ExoPlayer
                    val playTrack: (SduiTrack) -> Unit = { track ->
                        currentTrack = track
                        lifecycleScope.launch {
                            val streamRes = SynqEdgeApi.resolveStream(track.id, track.title, track.artist)
                            streamRes.onSuccess { resolution ->
                                currentTier = resolution.tier
                                SynqAudioController.playStream(resolution.streamUrl)
                            }.onFailure {
                                // Fallback
                                SynqAudioController.playStream("https://aac.saavncdn.com/752/68223e5cb3355b5746c033249b26b7fa_320.mp4")
                            }

                            val lyricsRes = SynqEdgeApi.fetchLyrics(track.title, track.artist)
                            lyricsRes.onSuccess { l ->
                                syncedLyrics = parseLrc(l.syncedLyrics ?: "")
                            }
                        }
                    }

                    Scaffold(
                        bottomBar = {
                            NavigationBar(
                                containerColor = Color(0xFF14171D),
                                tonalElevation = 8.dp
                            ) {
                                NavigationBarItem(
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                                    label = { Text("Home") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF00E676),
                                        selectedTextColor = Color(0xFF00E676),
                                        unselectedIconColor = Color(0xFF888888),
                                        unselectedTextColor = Color(0xFF888888),
                                        indicatorColor = Color.Transparent
                                    )
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    icon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                                    label = { Text("Search") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF00E676),
                                        selectedTextColor = Color(0xFF00E676),
                                        unselectedIconColor = Color(0xFF888888),
                                        unselectedTextColor = Color(0xFF888888),
                                        indicatorColor = Color.Transparent
                                    )
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 2,
                                    onClick = { selectedTab = 2 },
                                    icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = "Jam") },
                                    label = { Text("Jam") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF00E676),
                                        selectedTextColor = Color(0xFF00E676),
                                        unselectedIconColor = Color(0xFF888888),
                                        unselectedTextColor = Color(0xFF888888),
                                        indicatorColor = Color.Transparent
                                    )
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (selectedTab) {
                                0 -> {
                                    if (isLoadingFeed) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(color = Color(0xFF00E676))
                                        }
                                    } else {
                                        SduiFeedRenderer(
                                            sections = feedSections,
                                            onTrackClick = playTrack
                                        )
                                    }
                                }
                                1 -> {
                                    SynqSearchBar(
                                        query = searchQuery,
                                        onQueryChange = { q ->
                                            searchQuery = q
                                            searchJob?.cancel()
                                            if (q.length >= 2) {
                                                isSearching = true
                                                searchJob = lifecycleScope.launch {
                                                    delay(300)
                                                    val res = SynqEdgeApi.search(q)
                                                    res.onSuccess { searchResults = it }
                                                    isSearching = false
                                                }
                                            } else {
                                                searchResults = emptyList()
                                                isSearching = false
                                            }
                                        },
                                        onSearch = {},
                                        searchResults = searchResults,
                                        isSearching = isSearching,
                                        onTrackClick = playTrack
                                    )
                                }
                                2 -> {
                                    JamRoomScreen(
                                        roomCode = jamRoomCode,
                                        isHost = true,
                                        currentTrack = currentTrack?.let {
                                            SyncTrack(
                                                id = it.id,
                                                title = it.title,
                                                artist = it.artist,
                                                durationMs = if (durationMs > 0) durationMs else 210000L
                                            )
                                        },
                                        isPlaying = isPlaying,
                                        queue = emptyList(),
                                        onPlayPauseToggled = { SynqAudioController.togglePlayPause() },
                                        onSkipClicked = {},
                                        onLeaveClicked = { selectedTab = 0 }
                                    )
                                }
                            }

                            // Floating Cherry-Picked MiniPlayer
                            if (selectedTab != 2 && currentTrack != null) {
                                SynqMiniPlayer(
                                    track = currentTrack,
                                    isPlaying = isPlaying,
                                    progressFraction = if (durationMs > 0) playbackPositionMs.toFloat() / durationMs else 0f,
                                    isJamConnected = isJamConnected,
                                    onPlayPauseClick = { SynqAudioController.togglePlayPause() },
                                    onSkipNextClick = {},
                                    onClick = { showFullPlayer = true },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }

                    // Full Player BottomSheet (Spotify + SimpMusic + Velune Synced Lyrics)
                    if (showFullPlayer && currentTrack != null) {
                        SynqFullPlayerSheet(
                            track = currentTrack,
                            isPlaying = isPlaying,
                            currentPositionMs = playbackPositionMs,
                            durationMs = if (durationMs > 0) durationMs else 210000L,
                            audioTier = currentTier,
                            syncedLyrics = syncedLyrics,
                            isJamConnected = isJamConnected,
                            onDismiss = { showFullPlayer = false },
                            onPlayPause = { SynqAudioController.togglePlayPause() },
                            onSeek = { seekMs -> SynqAudioController.seekTo(seekMs) },
                            onSkipNext = {},
                            onSkipPrev = {},
                            onJamClick = {
                                showFullPlayer = false
                                selectedTab = 2
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun parseLrc(lrcText: String): List<LyricLine> {
    if (lrcText.isBlank()) return emptyList()
    val lines = mutableListOf<LyricLine>()
    val regex = Regex("\\[(\\d{2}):(\\d{2})\\.(\\d{2,3})\\](.*)")
    for (line in lrcText.lines()) {
        val match = regex.find(line)
        if (match != null) {
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val msPart = match.groupValues[3]
            val ms = if (msPart.length == 2) (msPart.toLongOrNull() ?: 0L) * 10 else (msPart.toLongOrNull() ?: 0L)
            val totalMs = min * 60000 + sec * 1000 + ms
            val text = match.groupValues[4].trim()
            if (text.isNotBlank()) {
                lines.add(LyricLine(totalMs, text))
            }
        }
    }
    return lines
}
