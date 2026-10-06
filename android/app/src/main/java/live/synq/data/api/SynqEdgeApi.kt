package live.synq.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import live.synq.data.model.LyricsResponse
import live.synq.data.model.SduiFeedResponse
import live.synq.data.model.SduiTrack
import live.synq.data.model.StreamResolutionResponse
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object SynqEdgeApi {
    private const val BASE_URL = "https://synq-edge.anne2356.workers.dev"
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun fetchHomeFeed(): Result<SduiFeedResponse> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$BASE_URL/api/v1/feed/home")
                .build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return@withContext Result.failure(Exception("HTTP ${resp.code}"))
            val body = resp.body?.string() ?: return@withContext Result.failure(Exception("Empty body"))
            val parsed = json.decodeFromString<SduiFeedResponse>(body)
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun search(query: String): Result<List<SduiTrack>> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
            val req = Request.Builder()
                .url("$BASE_URL/api/v1/search?q=$encoded")
                .build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return@withContext Result.failure(Exception("HTTP ${resp.code}"))
            val body = resp.body?.string() ?: return@withContext Result.failure(Exception("Empty body"))
            
            // Search returns { "tracks": [...] }
            val map = json.decodeFromString<Map<String, List<SduiTrack>>>(body)
            Result.success(map["tracks"] ?: emptyList())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveStream(trackId: String, title: String, artist: String): Result<StreamResolutionResponse> = withContext(Dispatchers.IO) {
        try {
            val encId = URLEncoder.encode(trackId, StandardCharsets.UTF_8.name())
            val encTitle = URLEncoder.encode(title, StandardCharsets.UTF_8.name())
            val encArtist = URLEncoder.encode(artist, StandardCharsets.UTF_8.name())
            val req = Request.Builder()
                .url("$BASE_URL/api/v1/stream/resolve?id=$encId&title=$encTitle&artist=$encArtist")
                .build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return@withContext Result.failure(Exception("HTTP ${resp.code}"))
            val body = resp.body?.string() ?: return@withContext Result.failure(Exception("Empty body"))
            val parsed = json.decodeFromString<StreamResolutionResponse>(body)
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchLyrics(title: String, artist: String): Result<LyricsResponse> = withContext(Dispatchers.IO) {
        try {
            val encTitle = URLEncoder.encode(title, StandardCharsets.UTF_8.name())
            val encArtist = URLEncoder.encode(artist, StandardCharsets.UTF_8.name())
            val req = Request.Builder()
                .url("$BASE_URL/api/v1/lyrics?title=$encTitle&artist=$encArtist")
                .build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return@withContext Result.failure(Exception("HTTP ${resp.code}"))
            val body = resp.body?.string() ?: return@withContext Result.failure(Exception("Empty body"))
            val parsed = json.decodeFromString<LyricsResponse>(body)
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
