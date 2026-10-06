package live.synq.sync

import kotlinx.serialization.Serializable

@Serializable
data class SyncTrack(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String = "",
    val durationMs: Long = 0L
)

@Serializable
data class SyncPlaybackState(
    val currentTrack: SyncTrack? = null,
    val isPlaying: Boolean = false,
    val anchorPositionMs: Long = 0L,
    val anchorTimestampMs: Long = 0L
)

@Serializable
data class SyncRoomState(
    val roomId: String = "",
    val hostId: String = "",
    val mode: String = "DEMOCRATIC",
    val playback: SyncPlaybackState = SyncPlaybackState(),
    val queue: List<SyncTrack> = emptyList()
)
