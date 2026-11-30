# PlayTube (`com.suvo.playtube`)

Native Jetpack Compose YouTube video client for Android 12+ (`minSdk = 31`, `targetSdk = 35`) inspired by SimpMusic's InnerTube + Media3 architecture, built specifically for full YouTube video playback.

## Features
- **YouTube InnerTube Feed & Search**: Loads Home feed (`FEwhat_to_watch`), category filter chips, infinite scroll pagination, Search, and Up-Next related videos (`/youtubei/v1/next`).
- **2-Tier Stream Resolver**: NewPipeExtractor primary stream resolution (adaptive HD video + best audio merged via Media3 `MergingMediaSource`, muxed fallback, and HLS live) with InnerTube `ANDROID_VR` fallback and URL expiry caching.
- **Dual UI Mode (Switchable in Settings)**:
  1. **iOS Liquid Glass (Android 12+)**: Frosted dark glass surfaces, specular gradient rim, floating capsule navigation, and `RenderEffect` blur helper.
  2. **Material Compose**: Material 3 Dynamic You (`dynamicDarkColorScheme`) tonal surfaces.
- **Thumbnail-Based Dynamic UI**: Extracts dominant and vibrant hues from the active video thumbnail via AndroidX Palette and smoothly animates ambient gradients, glass tints, and accent highlights.
- **Full Playback Controls**:
  - Background playback via Media3 `MediaLibraryService` + `MediaSession` media notification controls
  - Floating draggable overlay window (`FloatingPlayerService`) + Android Picture-in-Picture (auto-PiP on Home)
  - 5-Band Equalizer + Presets + BassBoost + LoudnessEnhancer (`EqualizerController`)
  - Sleep Timer (15/30/45/60 min + End of Video with 3-second fade-out)
  - Offline Downloads via Media3 `DownloadService` + `SimpleCache`

## Build Instructions
1. Open this folder in **Android Studio Ladybug (2024.2+)** with JDK 17.
2. Let Gradle sync (`gradle/libs.versions.toml` resolves Maven Central, Google, and JitPack for `NewPipeExtractor`).
3. Run `./gradlew assembleDebug` or click **Run** on an Android 12+ device.
# PlayTube
