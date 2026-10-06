package live.synq

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import live.synq.ui.screens.*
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
                    var selectedTab by remember { mutableStateOf(0) } // 0: Home, 1: Search, 2: Jam, 3: Library, 4: Settings
                    var feedSections by remember { mutableStateOf<List<SduiSection>>(emptyList()) }
                    var isLoadingFeed by remember { mutableStateOf(true) }

                    var searchQuery by remember { mutableStateOf("") }
                    var searchResults by remember { mutableStateOf<List<SduiTrack>>(emptyList()) }
                    var isSearching by remember { mutableStateOf(false) }
                    var searchJob by remember { mutableStateOf<Job?>(null) }

                    // Real Audio Player state from ExoPlayer
                    val isPlaying by SynqAudioController.isPlaying.collectAsState()
                    val playbackPositionMs by SynqAudioController.currentPositionMs.collectAsState()
                    val durationMs by SynqAudioController.durationMs.collectAsState()

                    var currentTrack by remember { mutableStateOf<SduiTrack?>(null) }
                    var playbackQueue by remember { mutableStateOf<List<SduiTrack>>(emptyList()) }
                    var currentTier by remember { mutableStateOf("TIER_1_320K") }
                    var showFullPlayer by remember { mutableStateOf(false) }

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
                                playbackQueue = it.sections[0].items
                            }
                        }.onFailure {
                            isLoadingFeed = false
                        }
                    }

                    // Dynamic Stream Resolver Callback
                    var playTrack: (SduiTrack) -> Unit = {}
                    val skipNext: () -> Unit = {
                        val currentIndex = playbackQueue.indexOfFirst { it.id == currentTrack?.id }
                        if (currentIndex != -1 && currentIndex + 1 < playbackQueue.size) {
                            playTrack(playbackQueue[currentIndex + 1])
                        } else if (playbackQueue.isNotEmpty()) {
                            playTrack(playbackQueue[0])
                        }
                    }

                    val skipPrev: () -> Unit = {
                        val currentIndex = playbackQueue.indexOfFirst { it.id == currentTrack?.id }
                        if (currentIndex > 0) {
                            playTrack(playbackQueue[currentIndex - 1])
                        } else if (playbackQueue.isNotEmpty()) {
                            playTrack(playbackQueue.last())
                        }
                    }

                    playTrack = { track ->
                        currentTrack = track
                        lifecycleScope.launch {
                            val streamRes = SynqEdgeApi.resolveStream(
                                trackId = track.id,
                                title = track.title,
                                artist = track.artist
                            )
                            streamRes.onSuccess { streamInfo: live.synq.data.model.StreamResolutionResponse ->
                                currentTier = streamInfo.tier
                                SynqAudioController.playStream(streamInfo.streamUrl)
                            }.onFailure {
                                val ytFallback = "https://synq-edge.anne2356.workers.dev/api/v1/stream/direct?id=${track.id}"
                                SynqAudioController.playStream(ytFallback)
                            }
                        }
                    }

                    Scaffold(
                        bottomBar = {
                            NavigationBar(
                                containerColor = Color(0xFF13171F),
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
                                NavigationBarItem(
                                    selected = selectedTab == 3,
                                    onClick = { selectedTab = 3 },
                                    icon = { Icon(Icons.Rounded.LibraryMusic, contentDescription = "Library") },
                                    label = { Text("Library") },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFF00E676),
                                        selectedTextColor = Color(0xFF00E676),
                                        unselectedIconColor = Color(0xFF888888),
                                        unselectedTextColor = Color(0xFF888888),
                                        indicatorColor = Color.Transparent
                                    )
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 4,
                                    onClick = { selectedTab = 4 },
                                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                                    label = { Text("Settings") },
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
                                    HomeScreen(
                                        feedSections = feedSections,
                                        isLoading = isLoadingFeed,
                                        onTrackClick = playTrack,
                                        onOpenSettings = { selectedTab = 4 },
                                        onOpenSearch = { selectedTab = 1 },
                                        onStartJam = { selectedTab = 2 }
                                    )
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
                                3 -> {
                                    LibraryScreen(
                                        onTrackClick = playTrack
                                    )
                                }
                                4 -> {
                                    SettingsScreen(
                                        currentAudioTier = currentTier,
                                        onAudioTierChange = { tier -> currentTier = tier },
                                        edgeLatencyMs = 28L,
                                        onReconnectEdge = {}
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
                                    onSkipNextClick = skipNext,
                                    onClick = { showFullPlayer = true },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }

                    // Full Player BottomSheet (Cover, Lyrics, Queue, Equalizer)
                    if (showFullPlayer && currentTrack != null) {
                        SynqFullPlayerSheet(
                            track = currentTrack,
                            isPlaying = isPlaying,
                            currentPositionMs = playbackPositionMs,
                            durationMs = if (durationMs > 0) durationMs else 210000L,
                            audioTier = currentTier,
                            queue = playbackQueue,
                            onPlayPause = { SynqAudioController.togglePlayPause() },
                            onSeek = { seekMs -> SynqAudioController.seekTo(seekMs) },
                            onSkipNext = skipNext,
                            onSkipPrev = skipPrev,
                            onDismiss = { showFullPlayer = false },
                            onSelectQueueTrack = playTrack
                        )
                    }
                }
            }
        }
    }
}
