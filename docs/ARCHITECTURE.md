# YouTube Music Jam Sync & Client — Project Requirements & Architecture

## 1. Project Overview & Product Vision
* **Product Type:** A standalone, native Android music client providing ad-free YouTube Music streaming, background playback, and real-time **Host-to-Guest "Jam / Listen Together" synchronization**.
* **Base Architecture & UI Foundation:** Built upon **[PixelPlayerOSS](https://github.com/PixelPlayerHQ/PixelPlayerOSS)** by `PixelPlayerHQ` / `lostf1sh`.
* **Design Philosophy:** Strict adherence to Google's **Material 3 Expressive (M3E)** design system (Android 15 / Pixel standard). Eliminates idiosyncratic or "quirky" third-party UI paradigms in favor of clean Google design tokens, fluid spring physics, dynamic theming, and authentic typography.
* **Core Value Propositions:**
  * **100% Free Background Playback:** Native AndroidX Media3 (ExoPlayer) foreground service ensures audio never stops when the screen is locked or apps are switched.
  * **Zero Ads:** Direct audio stream extraction without video ad pre-rolls or banners.
  * **Host-to-Guest Lockstep Sync:** Host actions (play, pause, seek, track change) are instantly mirrored across all guests.
  * **Shared Collaborative Live Queue:** Real-time queue updates where room participants can add, remove, and reorder songs.

---

## 2. Decided Technologies & Technical Stack

### 2.1 Core Application Base
* **Base Foundation:** **[PixelPlayerOSS](https://github.com/PixelPlayerHQ/PixelPlayerOSS)** (GPLv3)
* **Language & Framework:** 100% Kotlin + Jetpack Compose
* **Design System:** Material 3 Expressive (M3E) + Dynamic Color (Material You)
* **Audio Engine:** AndroidX Media3 (ExoPlayer) with `MediaSessionService`
* **Dependency Injection:** Dagger Hilt
* **Build Target:** Android 15+ ready (compileSdk 37)

### 2.2 Real-Time Jam Synchronization Protocol & Infrastructure
* **Selected Technology:** **Cloudflare Workers + Durable Objects (Serverless Edge) with WebSocket Hibernation**
* **Why Cloudflare Edge over Traditional Brokers:**
  * **Zero VM Maintenance:** No Linux OS patching, no SSH keys, no Docker crashes, no open ports to secure.
  * **Global Low Latency (<25ms):** Cloudflare runs across 330+ edge locations worldwide. Participants connect to the edge point closest to them.
  * **1 Room = 1 Durable Object Actor:** Durable Objects guarantee **single-threaded consistency**. Race conditions between simultaneous song skips or queue additions are impossible because all operations for a room execute sequentially in that room's DO instance.
  * **Stateful Edge Memory with Zero-Cost Hibernation:** Room state (queue, playback position, active participant list) lives in-memory in the DO. While music is playing smoothly, sockets enter **Hibernation**, consuming **0 GB-s of compute**.
  * **Alarms API for Edge-Authoritative Autoplay:** If the host's phone runs out of battery, enters aggressive Android battery saver, or drops cellular connection, the DO's `storage.setAlarm(songEndTimestamp)` triggers automatically on the edge to skip to the next queue track for all remaining guests.
* **Security & Anti-Tamper Architecture:**
  * **Edge Token Gatekeeper:** The Worker verifies HMAC authorization tokens on WebSocket handshake before passing the connection to the Durable Object. Modded or unauthorized clients are dropped at the edge.
  * **Google Play Integrity API:** Client fetches hardware-attested token from Google Play Services; Cloudflare Worker validates the token with Google's API before issuing room access.
  * **Native C++ Security Layer (JNI/NDK):** Sensitive HMAC generation and handshake routines compiled into an obfuscated `.so` binary (`libjamcore.so`).
  * **ProGuard / R8 Obfuscation:** Shrinks and obfuscates all Kotlin classes.
* **Message Schema (Edge WebSocket Protocol):**
  * `SYNC_STATE`: Play/pause state, current track, anchor millisecond, server timestamp.
  * `QUEUE_OP`: Atomic ADD, REMOVE, REORDER, or CLEAR operations executed deterministically by the Durable Object.
  * `HEARTBEAT / PING`: Managed by the platform layer, keeping radio wakeups minimal.

### 2.3 Online Music Streaming & Audio Pipeline
* **Selected Architecture:** **Hybrid Multi-Source Streaming Pipeline**
* **Catalog & Discovery Provider:** YouTube Music InnerTube (`YouTubeInternal` / `NewPipeExtractor`)
  * Provides 100% of the music discovery, artist profiles, trending charts, playlists, search, and high-res album artwork.
* **Audio Stream Resolver Strategy (Tiered Bitrate Engine):**
  * **Tier 1 (High-Fidelity 320 kbps / FLAC):** When a track is selected, the audio pipeline resolves metadata against high-bitrate sources (JioSaavn 3DES decryptor for 320 kbps AAC/MP3, or Hi-Fi endpoints).
  * **Tier 2 (YouTube Native 160 kbps Opus Fallback):** If a track is a live recording, remix, user upload, or unavailable on Tier 1, the pipeline automatically falls back to raw YouTube InnerTube 160 kbps Opus streams.
* **Benefits:** Guarantees universal track availability (since any YouTube video/song plays) while delivering audiophile-grade 320k/FLAC audio whenever available, completely free and ad-free.

### 2.4 Collaborative Live Queue & Role-Based Permissions
* **Host-Configurable Room Permissions:**
  * **Democratic Mode (Default for social jams):** Any participant can search, add tracks to the queue, remove tracks they added, and reorder upcoming tracks.
  * **Host-Controlled Mode (DJ / Broadcast Mode):** Only the Host has write authority over playback and queue order. Guests can view the queue, react/vote, or submit song requests into a pending approvals drawer.
  * **Dynamic Toggle:** The Host can switch permissions live at any point without restarting the room.
* **Deterministic Edge Queue Engine:**
  * All queue mutations (`QUEUE_ADD`, `QUEUE_REMOVE`, `QUEUE_REORDER`, `QUEUE_VOTE`) are evaluated sequentially by the room's Cloudflare Durable Object instance.
  * State snapshots are automatically broadcast to all active subscribers via WebSocket Hibernation.

---

### 2.5 Clock Drift & Latency Compensation Architecture
* **Selected Strategy:** **Hybrid 3-Tier Latency Compensation (SNTP + Pitch-Neutral Speed Warping + Hard Seek Threshold)**
* **Network Clock Synchronization:**
  * On room join, the Android client performs a 4-sample SNTP (Simple Network Time Protocol) ping against the Cloudflare edge Worker to compute:
    $$\text{RTT} = (t_4 - t_1) - (t_3 - t_2)$$
    $$\text{Clock Offset} = \frac{(t_2 - t_1) + (t_3 - t_4)}{2}$$
  * All room event timestamps are calculated against the synchronized edge clock, eliminating differences between individual phone system clocks.
* **Continuous Playback Drift Correction (Sub-50ms Lockstep):**
  * **Tier 1 (Tight Sync | Drift < 25ms):**
    * *Action:* **Zero correction**. Imperceptible to the human ear; listener feels exact unison.
  * **Tier 2 (Gentle Drift | 25ms to 800ms):**
    * *Action:* **Pitch-Neutral Speed Warping** via AndroidX Media3 `player.setPlaybackSpeed(speed)`.
    * If guest is slightly behind (+100ms), speed up to `1.02x` (2% faster).
    * If guest is slightly ahead (-100ms), slow down to `0.98x` (2% slower).
    * Media3's native Sonic audio processor adjusts tempo while preserving pitch completely. Music plays seamlessly without stutter, clicks, or noticeable tempo distortion until drift reaches `< 15ms`, at which point playback speed resets smoothly to `1.00x`.
  * **Tier 3 (Large Drift / User Scrubbing | Drift > 800ms):**
    * *Action:* **Instant Hard Seek** via `player.seekTo(targetPositionMs)`.
    * Used only when the host scrubs the timeline across minutes, skips tracks, or when a guest experiences heavy network throttling.

### 2.6 Room Discovery, Joining & Offline Resilience
* **Room Code & Link Sharing:**
  * **Compact 6-Character Room Codes:** Uppercase alphanumeric without ambiguous characters (e.g. `K9X2M4`), easy to type or read aloud.
  * **Deep Linking / App Links:** Universal HTTPS link (`https://jam.yourdomain.com/join/{ROOM_CODE}`) opens the app directly into the room.
  * **In-Person QR Code Scanner:** The Host screen displays a Material 3 QR code; friends scan with their phone's camera to join instantly in seconds.
* **Network & Offline Resilience (Cellular/Wi-Fi Transitions):**
  * **Exponential Backoff Reconnect:** Sockets reconnect automatically on network handover (Wi-Fi ↔ 4G/5G).
  * **Instant State Catch-Up:** Upon reconnection, the Durable Object immediately transmits the latest `STATE_SNAPSHOT` (current track, playhead offset calculated from edge clock, queue status). The client seamlessly resyncs without user intervention.

### 2.7 Ultra-Thin Native Shell & Server-Driven Architecture
* **Architectural Philosophy:** **Zero Sensitive Logic in APK — Server-Authoritative Cloudflare Edge Core**
* **Native Android Shell Responsibilities (Dumb Native Engine):**
  * **Audio Hardware Output:** AndroidX Media3 (ExoPlayer) foreground `MediaSessionService` (handles system audio focus, notification player, lock-screen controls, hardware volume keys, Bluetooth metadata, and Android Doze immunity).
  * **Native UI Presentation:** High-performance Material 3 Expressive (M3E) Jetpack Compose components rendered directly on Android's native graphics pipeline.
  * **Device Sensor/Camera Access:** Hardware QR scanner and deep link router.
  * **Local Encrypted Storage:** Storing short-lived edge session tokens in Android Keystore / EncryptedSharedPreferences.
* **Cloudflare Worker & Edge Core Responsibilities (Authoritative Brain):**
  * **Dynamic Server-Driven UI (SDUI) & Layouts:** Home tabs, playlists, trending carousels, and section headers are returned as structured JSON/Protobuf components from the Worker. Layouts and visual promotions can be altered globally in real-time without releasing an APK update to the Play Store.
  * **Audio Stream & Extraction Engine:** Stream decryption (JioSaavn 3DES keys, YouTube cipher signature deciphering, token rotation, FLAC CDN URLs) is computed entirely on the Cloudflare edge. If YouTube changes their InnerTube cipher or signature algorithms tomorrow, we patch the Cloudflare Worker in 30 seconds—all installed user APKs keep working instantly without Play Store updates.
  * **Real-Time Jam & Edge State:** Cloudflare Durable Objects maintain the authoritative playhead, queue state, and DO Alarms for automatic track progression.
  * **User Management & Remote Policy Engine:**
    * User authentication, identity, and profile data.
    * Remote feature flags, room concurrency limits, and forced minimum client version gating.
    * Ban / abuse management: Rogue devices or revoked tokens are dropped instantly at the Cloudflare edge without modifying client code.

### 2.8 User Analytics, Listening History & Taste Recommendations
* **Architectural Strategy:** **Dual-Engine Recommendation Pipeline (YouTube InnerTube Radio + Cloudflare Edge Vector Embeddings)**
* **Zero User Privacy Compromise:**
  * No Google login required by default (avoids user Google account ban risks).
  * Device/User profile stored anonymously with cryptographic UUID on **Cloudflare D1 (Serverless SQLite)** + **Cloudflare KV**.
* **Engine 1: YouTube Dynamic Radio & Seed Continuity (Instant Personalization)**
  * When a user plays or likes a song, Cloudflare queries InnerTube's `/next` endpoint with the track ID as seed (`params: "wAEB"`).
  * Returns YouTube's native algorithmic playlist continuation, recommendations, and auto-generated artist mixes directly.
* **Engine 2: Cloudflare Edge Taste Profiling (Private AI Recommendation Engine)**
  * **Listening History & Event Tracking:** As the user listens, the Android shell silently logs lightweight engagement events (`SONG_COMPLETE`, `SKIP_BEFORE_30S`, `LIKE`, `REPEAT`) to the Cloudflare Worker.
  * **Taste Vector Embeddings (Cloudflare Vectorize + Workers AI):**
    * Uses **Workers AI** (`@cf/baai/bge-small-en-v1.5`, free tier) to compute musical taste vector embeddings based on listened artists, genres, and moods.
    * Matches the user's vector against trending tracks in **Cloudflare Vectorize** to generate hyper-personalized "Daily Discover" and "Forgotten Favorites" mixes.
  * **Collaborative Jam Taste Fusion:**
    * When multiple people join a Jam room, the Durable Object merges the taste vectors of all participants to compute a **"Blend" recommendation** (finding overlapping tracks that everyone in the room enjoys).

### 2.9 Identity, Authentication & Guest vs Registered User Tiers
* **Dual-Tier Identity Model:**
  * **Tier 1: Instant Anonymous Guest (Zero Barrier to Entry)**
    * New users or friends scanning a Jam QR code can jump straight into listening without being forced to create an account.
    * Assigned a persistent anonymous UUID stored in Android Keystore / EncryptedSharedPreferences.
    * Can listen, search, and join Jam sessions immediately.
    * *Restrictions:* Subject to stricter rate limits; listening history is tied only to the local device.
  * **Tier 2: Sign-in with Google (Official Android Credential Manager API)**
    * One-tap native Google Sign-in bottom sheet without web redirects or passwords.
    * **Cloudflare Verification:** Android client sends the Google `id_token` (JWT) to the Cloudflare Worker, which validates it against Google's public JWKS keys (`https://www.googleapis.com/oauth2/v3/certs`).
    * **Persistent Cloud Sync & Privileges:**
      * Cross-device synchronization of playlists, liked songs, and listening history via **Cloudflare D1**.
      * Host privileges for hosting large Jam rooms.
      * Personalized AI recommendations (Daily Mix, Discoveries) saved to their Google-associated account.
* **Security & Sybil Attack Protection:**
  * Google OAuth gives us verified user emails, preventing bot spam and fake room flood attacks.
  * Toxic or abusive users can be banned at the Google account ID level on Cloudflare D1 with instant edge revocation.
  * **YouTube Account Isolation:** We strictly use Google Sign-in for *our app's identity layer* (OpenID Connect / OAuth2), **never** logging into the user's YouTube account directly. This ensures 100% safety—users never risk their YouTube or Google accounts getting flagged or banned by Google.

---

## 3. Implementation Roadmap
* **Phase 1:** PixelPlayer Core Setup & Material 3 Expressive UI Baseline.
* **Phase 2:** Cloudflare Durable Object Worker Deployment (WebSocket Hibernation + Alarms).
* **Phase 3:** Android Cloudflare Real-Time Client & HiveMQ/WebSocket Binding.
* **Phase 4:** Hybrid Audio Stream Resolver (YouTube InnerTube + JioSaavn 320k/FLAC).
* **Phase 5:** 3-Tier Clock Sync Engine (SNTP + Sonic Speed Warping).
* **Phase 6:** Production Hardening (Google Play Integrity, Native C++ JNI, R8/ProGuard).
