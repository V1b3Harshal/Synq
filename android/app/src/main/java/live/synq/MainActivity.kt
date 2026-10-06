package live.synq

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import live.synq.sync.SyncTrack
import live.synq.ui.screens.JamRoomScreen
import live.synq.ui.theme.SynqTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SynqTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var isPlaying by remember { mutableStateOf(false) }
                    val dummyTrack = remember {
                        SyncTrack(
                            id = "dQw4w9WgXcQ",
                            title = "Never Gonna Give You Up",
                            artist = "Rick Astley",
                            durationMs = 212000L
                        )
                    }
                    val dummyQueue = remember {
                        listOf(
                            SyncTrack(id = "1", title = "Blinding Lights", artist = "The Weeknd"),
                            SyncTrack(id = "2", title = "Levitating", artist = "Dua Lipa"),
                            SyncTrack(id = "3", title = "Starboy", artist = "The Weeknd")
                        )
                    }

                    JamRoomScreen(
                        roomCode = "K9X2M4",
                        isHost = true,
                        currentTrack = dummyTrack,
                        isPlaying = isPlaying,
                        queue = dummyQueue,
                        onPlayPauseToggled = { isPlaying = !isPlaying },
                        onSkipClicked = {},
                        onLeaveClicked = { finish() }
                    )
                }
            }
        }
    }
}
