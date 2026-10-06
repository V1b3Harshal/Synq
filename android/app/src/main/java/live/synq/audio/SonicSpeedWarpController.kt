package live.synq.audio

import androidx.media3.common.Player
import kotlin.math.abs

/**
 * Sonic Pitch-Neutral Speed Warping Controller
 * 
 * Dynamically adjusts ExoPlayer playback speed (0.98x - 1.02x) via the internal
 * Sonic audio processor to eliminate clock drift (<30ms) without audible pitch shift,
 * clicks, or buffering pauses.
 */
class SonicSpeedWarpController(private val player: Player) {

    companion object {
        const val TIGHT_SYNC_THRESHOLD_MS = 25L      // Imperceptible zone -> 1.00x
        const val GENTLE_DRIFT_THRESHOLD_MS = 800L    // Speed warp zone -> 0.98x - 1.02x
        const val SPEED_WARP_FAST = 1.02f             // 2% speed-up
        const val SPEED_WARP_SLOW = 0.98f             // 2% slow-down
        const val SPEED_NORMAL = 1.00f
    }

    private var currentSpeed: Float = SPEED_NORMAL

    /**
     * Evaluates clock drift between local playback position and edge anchor time.
     * 
     * @param localPositionMs Current position from local player.currentPosition
     * @param expectedPositionMs Calculated position from (anchorPos + (edgeNow - anchorTs))
     */
    fun reconcileDrift(localPositionMs: Long, expectedPositionMs: Long) {
        val driftMs = localPositionMs - expectedPositionMs

        when {
            // Tier 1: Tight Sync (< 25ms drift)
            abs(driftMs) <= TIGHT_SYNC_THRESHOLD_MS -> {
                if (currentSpeed != SPEED_NORMAL) {
                    setSpeed(SPEED_NORMAL)
                }
            }

            // Tier 2: Gentle Drift (25ms to 800ms) -> Pitch-neutral Sonic warping
            abs(driftMs) <= GENTLE_DRIFT_THRESHOLD_MS -> {
                if (driftMs < 0) {
                    // Local player is behind the host -> Speed up 2%
                    if (currentSpeed != SPEED_WARP_FAST) {
                        setSpeed(SPEED_WARP_FAST)
                    }
                } else {
                    // Local player is ahead of the host -> Slow down 2%
                    if (currentSpeed != SPEED_WARP_SLOW) {
                        setSpeed(SPEED_WARP_SLOW)
                    }
                }
            }

            // Tier 3: Macro Desync (> 800ms) -> Instant hard seek
            else -> {
                setSpeed(SPEED_NORMAL)
                player.seekTo(expectedPositionMs)
            }
        }
    }

    private fun setSpeed(targetSpeed: Float) {
        currentSpeed = targetSpeed
        player.setPlaybackSpeed(targetSpeed)
    }

    fun reset() {
        setSpeed(SPEED_NORMAL)
    }
}
