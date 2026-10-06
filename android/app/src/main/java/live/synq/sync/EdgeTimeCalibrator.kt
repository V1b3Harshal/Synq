package live.synq.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException

/**
 * High-Precision SNTP Edge Clock Calibrator
 * Measures Round Trip Time (RTT) to the nearest Cloudflare Edge location
 * and computes the exact clock offset against the edge master clock.
 */
object EdgeTimeCalibrator {

    private val httpClient = OkHttpClient()
    private var clockOffsetMs: Long = 0L
    private var lastCalibratedAt: Long = 0L

    val isCalibrated: Boolean
        get() = lastCalibratedAt > 0

    /**
     * Calibrate clock using 4 successive SNTP samples
     */
    suspend fun calibrate(edgeTimeEndpoint: String = "https://synq-edge.anne2356.workers.dev/api/v1/time"): Long = withContext(Dispatchers.IO) {
        val offsets = mutableListOf<Long>()

        for (i in 0 until 4) {
            val t1 = System.currentTimeMillis()
            val request = Request.Builder().url(edgeTimeEndpoint).build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string() ?: ""
                        val t4 = System.currentTimeMillis()
                        val json = JSONObject(body)
                        val tServer = json.optLong("edgeTimestampMs", t4)

                        // Assuming symmetric edge transit:
                        // Offset = tServer - ((t1 + t4) / 2)
                        val offset = tServer - ((t1 + t4) / 2)
                        offsets.add(offset)
                    }
                }
            } catch (_: IOException) {}
        }

        if (offsets.isNotEmpty()) {
            // Take the median offset to discard outlier spikes
            offsets.sort()
            clockOffsetMs = offsets[offsets.size / 2]
            lastCalibratedAt = System.currentTimeMillis()
        }

        clockOffsetMs
    }

    /**
     * Returns edge-calibrated epoch millisecond
     */
    fun now(): Long {
        return System.currentTimeMillis() + clockOffsetMs
    }
}
