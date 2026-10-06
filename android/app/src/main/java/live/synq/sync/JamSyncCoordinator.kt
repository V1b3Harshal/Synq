package live.synq.sync

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import live.synq.audio.SonicSpeedWarpController
import org.json.JSONObject

/**
 * Jam Synchronization Coordinator
 * Bridges incoming Cloudflare Durable Object events to Media3 ExoPlayer
 * and continuously runs the 3-Tier Sonic drift reconciliation loop.
 */
class JamSyncCoordinator(
    private val player: Player,
    private val webSocketClient: JamWebSocketClient
) {
    private val warpController = SonicSpeedWarpController(player)
    private val scope = CoroutineScope(Dispatchers.Main)

    private var isSyncingFromRemote = false
    private var isHost = false
    private var syncJob: Job? = null

    private var currentAnchorPosMs: Long = 0L
    private var currentAnchorTsMs: Long = 0L
    private var isPlayingRemote: Boolean = false

    init {
        setupPlayerListener()
        observeWebSocketMessages()
    }

    fun startSyncLoop() {
        syncJob?.cancel()
        syncJob = scope.launch {
            while (isActive) {
                if (isPlayingRemote && !isHost) {
                    val edgeNow = EdgeTimeCalibrator.now()
                    val expectedPos = currentAnchorPosMs + (edgeNow - currentAnchorTsMs)
                    val localPos = player.currentPosition

                    // Evaluate drift and apply Sonic 0.98x - 1.02x speed warping
                    warpController.reconcileDrift(localPos, expectedPos)
                }
                delay(1000) // Reconcile once per second
            }
        }
    }

    fun stopSyncLoop() {
        syncJob?.cancel()
        syncJob = null
        warpController.reset()
    }

    private fun setupPlayerListener() {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                // Ignore local event if triggered by remote sync to prevent loops
                if (isSyncingFromRemote || !isHost) return

                val action = if (isPlaying) "PLAY" else "PAUSE"
                val payload = JSONObject().apply {
                    put("positionMs", player.currentPosition)
                }
                webSocketClient.sendAction(action, payload)
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                if (isSyncingFromRemote || !isHost) return

                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    val payload = JSONObject().apply {
                        put("targetPositionMs", newPosition.positionMs)
                    }
                    webSocketClient.sendAction("SEEK", payload)
                }
            }
        })
    }

    private fun observeWebSocketMessages() {
        scope.launch {
            webSocketClient.incomingMessages.collect { rawJson ->
                handleIncomingMessage(rawJson)
            }
        }
    }

    private fun handleIncomingMessage(rawJson: String) {
        val json = JSONObject(rawJson)
        val type = json.optString("type")

        when (type) {
            "PLAYBACK_UPDATE", "STATE_SNAPSHOT" -> {
                val playback = if (type == "PLAYBACK_UPDATE") {
                    json.optJSONObject("playback")
                } else {
                    json.optJSONObject("state")?.optJSONObject("playback")
                } ?: return

                isPlayingRemote = playback.optBoolean("isPlaying", false)
                currentAnchorPosMs = playback.optLong("anchorPositionMs", 0L)
                currentAnchorTsMs = playback.optLong("anchorTimestampMs", System.currentTimeMillis())

                if (!isHost) {
                    applyRemotePlaybackState()
                }
            }
        }
    }

    private fun applyRemotePlaybackState() {
        isSyncingFromRemote = true
        try {
            val edgeNow = EdgeTimeCalibrator.now()
            val expectedPos = currentAnchorPosMs + (edgeNow - currentAnchorTsMs)

            if (isPlayingRemote) {
                player.seekTo(expectedPos)
                player.play()
            } else {
                player.seekTo(currentAnchorPosMs)
                player.pause()
            }
        } finally {
            isSyncingFromRemote = false
        }
    }
}
