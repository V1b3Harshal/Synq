# 🎵 Synq
> *Stream alone. Synq together.*

Synq is a high-performance, ad-free music streaming client and real-time social listening platform built for Android and powered by Cloudflare's serverless edge.

---

## 🌟 Core Highlights

- **⚡ Ultra-Thin Android Shell:** Built with Kotlin & Jetpack Compose using Google's **Material 3 Expressive (M3E)** design tokens. Zero bloat, zero reverse-engineering logic in the APK.
- **🎧 Seamless Background Playback:** Powered by **AndroidX Media3 (ExoPlayer)** with an active foreground `MediaSessionService`. Immune to Android Doze mode, plays with screen locked.
- **🔊 Hybrid Multi-Source Audio Pipeline:**
  - **Tier 1:** High-Fidelity 320 kbps AAC/MP3 & FLAC audio stream resolution.
  - **Tier 2:** YouTube Music InnerTube Opus stream fallback for 100% universal catalog coverage.
- **🌐 Real-Time Jam Synchronization:**
  - **Cloudflare Workers + Durable Objects:** Actor-model state synchronization with zero-cost **WebSocket Hibernation**.
  - **Edge Alarms:** Playback continues even if the host's phone disconnects or sleeps.
  - **3-Tier Latency Compensation:** SNTP RTT edge clock calibration + Media3 Sonic pitch-neutral speed warping (`0.98x` - `1.02x`) for imperceptible <30ms lockstep synchronization without audio stutter.
- **🔒 Privacy-First Security & Identity:**
  - One-tap native Android Credential Manager sign-in via OpenID Connect (zero access to or risk for the user's Google/YouTube account).
  - Instant anonymous guest mode for zero-barrier room joining via 6-character room codes or QR codes.
  - Google Play Integrity attestation + edge HMAC token verification.

---

## 📁 Repository Layout

```
synq/
├── android/          # Ultra-Thin Native Android Shell (Kotlin, Compose M3E, Media3 ExoPlayer)
├── edge-worker/      # Cloudflare Workers + Durable Objects (TypeScript, WebSocket Hibernation, D1)
└── docs/             # Technical specifications, protocol schemas & architecture
    └── ARCHITECTURE.md
```

---

## 🚀 Getting Started

### Edge Worker Setup
```bash
cd edge-worker
pnpm install
pnpm run dev
```

### Android Shell Setup
Open the `/android` directory in Android Studio (Ladybug or newer) with JDK 21 and Android SDK 35+.

---

## 📄 License
Licensed under the [GNU General Public License v3.0](LICENSE).
