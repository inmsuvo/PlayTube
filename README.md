# PlayTube — Suvo Max Edition

A modern, deeply customizable Android YouTube video & music player built with **Kotlin**, **Jetpack Compose**, and **Media3 ExoPlayer**, featuring a custom AGSL **Liquid Glass** UI engine, 5 switchable UI themes, pro audio DSP, closed captions (CC), and a 6-client Multi-Client Ring stream resolver.

## Key Features

### Multi-Theme UI Engine & Deep Customization Studio
- **5 Switchable UI Themes**:
  - **Liquid Glass**: Real-time AGSL optical refraction & frosted blur surfaces
  - **Material 3**: Dynamic tonal surfaces adapting to active thumbnail artwork
  - **AMOLED Minimal**: True `#000000` pure black OLED canvas with crisp dividers
  - **Neon Cyber**: Electric cyan & magenta high-contrast accents
  - **Classic Tube**: Clean dark cinema aesthetic
- **Full List & Card Customization**:
  - Floating Capsule vs. Docked Full-Width Bottom Navigation (with optional Compact on Scroll)
  - Glass on List Items toggle
  - Card Corner Radius selector (`Sharp 10dp`, `Balanced 20dp`, `Rounded 28dp`)
  - List Item Density (`Compact`, `Balanced`, `Spacious`)
  - Toggleable **Channel Avatars**, **View Counts**, and **Duration Badges**
  - Custom Accent Color swatches, Pure AMOLED Black, Thumbnail Dynamic UI, and Beat Sync Glow
  - Home Feed section visibility toggles (`Following`, `Quick Picks`, `For You`, `Spotify Mix`)
- **Settings & Library Backup / Restore**: Export and restore all settings, UI customization, and local playlists via JSON clipboard backup.

### Complete Video Player Controls
- **Closed Captions (CC)**: One-tap CC toggle and multi-language subtitle track picker (`WebVTT` side-loaded via Media3 `MergingMediaSource`).
- **Loop & Playback Modes**: Repeat (`Off`, `Repeat One`, `Repeat All`), **A-B Loop** (mark A → mark B → clear), and **Autoplay Next** toggle.
- **Fullscreen Frame Modes**: Switch cleanly between `Fit`, `Crop`, `Fill`, `Fit Width`, and `Fit Height`.
- **Precision Controls**: Hold-to-2x speed, configurable double-tap seek (`5s`–`30s`), screen lock, Picture-in-Picture (PiP), Background Audio mode, and fixed theme-independent frosted video overlay controls.
- **Zero Shorts**: Focused strictly on full-length videos, music, and playlists.

### Pro Audio DSP Engine
- **12-Band Parametric Equalizer** + Bass Boost & Loudness Enhancer.
- **Spatial Audio DSP**: `Off`, `Studio`, and `Cinema` Haas stereo widening & room acoustics.
- **AutoEq Headphone Correction**: 13 built-in 12-band Harman target compensation curves (Sony WH-1000XM5/XM4, AirPods Pro 2, Galaxy Buds2 Pro, OnePlus Buds Pro 2, Nothing Ear (2), Sennheiser HD 650, Audio-Technica M50x, Moondrop Chu II, KZ ZSN Pro X, and more).
- **Slowed + Reverb** one-tap preset (`0.85x` speed & pitch + Schroeder comb-filter reverb).
- **Karaoke Vocal Remover**, **Skip Silence**, **Crossfade** (`0s`–`12s`), and independent playback speed (`0.25x`–`4.0x`).
- **Live Synced Lyrics** powered by LRCLIB.

### Streaming, Account & Community Enhancements
- **Default 6-Client Multi-Client Ring** (`VISIONOS`, `ANDROID_VR`, `IOS`, `TVHTML5`, `WEB_EMBEDDED_PLAYER`, `ANDROID`) with automatic fallback and optional `Standard` mode.
- **Separate Wi-Fi & Mobile Data Quality** preferences + optional **Cloudflare `1.1.1.1` DNS-over-HTTPS**.
- **Official YouTube Account Sign-In**: Chrome Custom Tab OAuth Device-Code flow with automatic token refresh (plus fallback Web Sign-In).
- **SponsorBlock Auto-Skip**, **Return YouTube Dislike**, **DeArrow Clean Titles**, and **Spotify Playlist / Track Importer**.

## Build & Tech Stack
- **Language**: Kotlin `2.3.10`
- **UI**: Jetpack Compose BOM `2026.02.00` + Material 3 + custom AGSL RuntimeShader (`minSdk 31`, `targetSdk 35`, `compileSdk 36`)
- **Media**: AndroidX Media3 ExoPlayer `1.5.1`
- **CI**: Automated GitHub Actions release APK workflow (`.github/workflows/build.yml`, JDK 17, Gradle 8.13)

---
Built by **Suvo** ([@inmsuvo](https://github.com/inmsuvo))
