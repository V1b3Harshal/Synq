package live.synq.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SduiTrack(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String? = null,
    val durationSeconds: Long = 0,
    val durationText: String? = null,
    val artworkUrl: String = ""
)

@Serializable
data class SduiSection(
    val id: String = "",
    val title: String = "",
    val subtitle: String? = null,
    val layout: String = "CAROUSEL",
    val items: List<SduiTrack> = emptyList()
)

@Serializable
data class SduiFeedResponse(
    val sections: List<SduiSection> = emptyList()
)

@Serializable
data class StreamResolutionResponse(
    val trackId: String = "",
    val tier: String = "",
    val streamUrl: String = "",
    val format: String = "",
    val bitrateKbps: Int = 0,
    val mimeType: String = ""
)

@Serializable
data class LyricsResponse(
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null
)
