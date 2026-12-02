# PlayTube

An Android YouTube video and music player built with **Jetpack Compose**, **Media3 ExoPlayer**, **NewPipeExtractor**, and a custom AGSL **Suvo Liquid Glass** design system.

| Attribute | Details |
| :--- | :--- |
| **Application ID** | `com.suvo.playtube` |
| **Version** | `2.1.0` (`versionCode = 5`) |
| **Minimum SDK** | Android 12 (`minSdk = 31`) |
| **Target / Compile SDK** | `targetSdk = 35` / `compileSdk = 36` |
| **Language & Runtime** | Kotlin `2.3.10`, Java 17, Coroutines `1.10.1` |

---

## Features

### Playback & Streaming
- **Media3 ExoPlayer Engine**: Adaptive HLS and DASH playback with fast-start buffering, `MediaLibraryService` (`PlaybackService`) integration, and continuous foreground media notifications across background track transitions.
- **Dual Stream Extraction Engine (Switchable in Settings)**: Choose between **Standard** (`NewPipeExtractor` + InnerTube fallbacks) and **Multi-Client Ring** (6-client 2026 InnerTube ring: `VISIONOS`, `ANDROID_VR`, `IOS`, `TVHTML5`, `WEB_EMBEDDED_PLAYER`, `ANDROID` with `visitorData`, `cpn`, and `supportXhr=false` with HD adaptive pairing) inside `StreamResolver`.
- **SponsorBlock, Return YouTube Dislike & Synced Lyrics**: Built-in `SuvoExtrasClient` auto-skips Sponsor/Intro/Outro/Self-Promo segments, displays community dislike counts on the player Dislike button, and opens a live tap-to-seek Synced Lyrics sheet (`LRCLIB`).
- **Reliable Up Next Queue**: Deduplicated, song-synchronized Up Next queue that refreshes immediately on every track change and clears stale playlist queues when starting a new video directly.
- **Full Player Controls & Gestures**: Double-tap ±10s seek, hold-to-2x speed, theme-independent frosted video overlay controls, fullscreen frame cycling (`Fit`, `Crop`, `Fill`, `Fit Width`, `Fit Height`), auto-PiP, and custom PiP controls.
- **Deep Links & Share Sheet**: Handles `youtube.com`, `m.youtube.com`, `music.youtube.com`, and `youtu.be` links directly as well as shared URLs via the Android Share Sheet.
- **Sleep Timer**: Countdown timer with a smooth 3-second volume fade-out or a **Stop at end of video** option (`SleepTimerManager`).

### AI-Powered "For You" Feed
- **Personalized Endless Feed**: Combines in-app watch telemetry, favorites, searches, and time-of-day context via `ForYouLlmClient`, `ForYouProfileStore`, and `ForYouFeedMixer`.
- **Resilient Ranking**: Queries the Kilo AI Gateway (`kilo-auto/free`) for keyword generation and candidate re-ranking, with deterministic local scoring as an automatic fallback and tie-breaker, channel diversity enforcement, and ~20% time-of-day exploration.
- **Collapsible Header Filters**: Tap the **PlayTube** title in the Home top bar to reveal the animated horizontal feed filter bar (`All`, `Music`, `Mixes`, `Gaming`, etc.); selecting a filter automatically collapses the bar.
- **Signed-In Experience**: Optional WebView-based YouTube sign-in (`WebSignInScreen`) unlocks the **Following** feed and signed-in video actions.

### Custom 12-Band DSP Equalizer
- **In-Pipeline Audio Processing**: `EqAudioProcessor` runs directly inside ExoPlayer's audio pipeline (`BaseAudioProcessor`), removing any dependency on device-specific vendor equalizer effects.
- **12 Peaking Bands**: `31 Hz`, `62 Hz`, `125 Hz`, `250 Hz`, `500 Hz`, `1 kHz`, `2 kHz`, `4 kHz`, `6 kHz`, `8 kHz`, `12 kHz`, and `16 kHz` with an interactive frequency curve editor (`EqCurveEditor`).
- **Rotary Effects & Limiter**: Dedicated circular rotary knobs (`EqRotaryKnob`) for **Preamp Gain** (`-12` to `+12 dB`), **Bass Shelf** (up to `+10 dB` @ `110 Hz`), **Loudness** (up to `+9 dB`), **Stereo Widen** (virtualizer), and a built-in soft **Limiter**.
- **15 Built-In Presets**: Flat, Bass Boost, Bass Reducer, Treble Boost, Vocal, Rock, Pop, Hip Hop, Electronic, Dance, Jazz, Acoustic, Classical, Heavy Metal, Relaxed, plus automatic `Custom` detection.

### Suvo Liquid Glass UI & Floating Navigation
- **Custom AGSL Liquid Glass Engine (`SuvoLiquidGlass.kt`)**: Zero third-party backdrop dependency — captures live Compose `GraphicsLayer` backdrops (`SuvoBackdrop`, `suvoBackdropSource`) and applies chained saturation, blur, AGSL edge lens refraction with 7-tap chromatic dispersion, and diagonal specular rim highlights on Android 13+ (with hardware blur + rim fallback on Android 12).
- **Dual Theme Architecture**: Switch between **Liquid Glass** (with optional frosted blur toggle) and **Material 3** (`PlayTubeDesign.kt`).
- **Floating Capsule Bottom Navigation (`SuvoBottomNav.kt`)**: Shared floating capsule bar for both Liquid Glass and Material 3 themes featuring 2nd-order damped spring physics, horizontal drag scrubbing with segment haptics, scroll-to-compact behavior (`SuvoNavScrollState`), procedural animated vector icons (`SuvoAnimatedNavIcon`), and an AGSL circular wave tab reveal (`SuvoTabRevealHost`).
- **Dynamic Visuals**: Thumbnail-driven dynamic color palettes (`ThumbnailDynamicTheme.kt` via `androidx.palette`) and real-time audio-reactive ambient glow (`BeatAnalyzer`, `BeatSyncEngine`, `BeatGlow`).
- **Windowed Lists & Grids**: Custom `WindowedLazyList` / `WindowedLazyRow` (`WindowedLazyList.kt`) with bounded sliding windows and hysteresis (`WindowSlideCalculator`) for smooth scrolling across Home, Search, Up Next, Library, and Comments, paired with List/Grid layout toggles and Voice Search (`VoiceSearchButton.kt`).

### Library & Offline Downloads
- **Offline Downloads**: Foreground Media3 `PlayTubeDownloadService` with progress tracking and management in `DownloadsScreen`.
- **Local Library & Spotify Import**: Persistent Favorites, custom Local Playlists, Watch History, and one-tap **Spotify Playlist / Album / Track Import** (`SuvoSpotifyImporter`) that resolves public Spotify links directly into playable PlayTube playlists.
- **Chrome Custom Tabs & Web Sign-In**: Sign in to YouTube via **Chrome Custom Tabs** (`androidx.browser`) or in-app WebView session sync (`WebSignInScreen`).

---

## Tech Stack

| Layer | Libraries & Versions |
| :--- | :--- |
| **UI & Design** | Jetpack Compose BOM `2026.02.00`, Material 3 `1.5.0-alpha14`, Custom AGSL `SuvoLiquidGlass` + `SuvoBottomNav`, Coil Compose `2.7.0`, AndroidX Palette `1.0.0` |
| **Media & Audio** | AndroidX Media3 `1.5.1` (`exoplayer`, `exoplayer-hls`, `exoplayer-dash`, `session`, `ui`), custom `EqAudioProcessor` DSP |
| **Extraction & Networking** | NewPipeExtractor `v0.27.1`, OkHttp `4.12.0`, Kotlinx Serialization JSON `1.8.0` |
| **State & Persistence** | AndroidX Lifecycle / ViewModel Compose `2.8.7`, Jetpack DataStore Preferences `1.1.1` |
| **Build & Tooling** | Android Gradle Plugin `8.13.2`, Gradle `8.13`, Core Library Desugaring (`desugar_jdk_libs_nio:2.1.3`), JUnit `4.13.2` |

---

## Project Structure

```text
PlayTube/
├── .github/workflows/
│   └── build.yml                  # CI workflow: SDK 36, font fetch, signed Release APK
├── app/
│   ├── build.gradle.kts           # App config (minSdk 31, targetSdk 35, compileSdk 36)
│   ├── proguard-rules.pro         # R8/ProGuard keep rules for release minification
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/suvo/playtube/
│       │   │   ├── MainActivity.kt
│       │   │   ├── PlayTubeApp.kt
│       │   │   ├── data/
│       │   │   │   ├── foryou/        # AI feed config, LLM client, mixer, profile, policy
│       │   │   │   ├── innertube/     # InnerTubeClient, StreamResolver, parsers
│       │   │   │   ├── model/         # Video & comment data models
│       │   │   │   ├── prefs/         # DataStore preferences & local library
│       │   │   │   └── repository/    # PlayTubeRepository
│       │   │   ├── player/            # ExoPlayer controller, PlaybackService, DSP EQ, BeatAnalyzer, downloads, sleep timer
│       │   │   ├── ui/
│       │   │   │   ├── components/    # WindowedLazyList, comments sheet, voice search
│       │   │   │   ├── screens/       # Home, Player, Downloads, Equalizer, Settings, WebSignIn
│       │   │   │   ├── theme/         # SuvoLiquidGlass, SuvoBottomNav, PlayTubeDesign, BeatGlow, knobs, sliders, dynamic theme
│       │   │   │   └── EqualizerActivity.kt
│       │   │   └── viewmodel/         # PlayTubeViewModel
│       │   └── res/
│       └── test/java/com/suvo/playtube/
│           ├── data/foryou/ForYouRefreshPolicyTest.kt
│           └── ui/components/WindowedListLogicTest.kt
├── gradle/libs.versions.toml      # Version catalog
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

---

## Getting Started

### Prerequisites
- **JDK 17** (Temurin or compatible)
- **Android SDK 36** (`platforms;android-36`, `build-tools;36.0.0`)
- **Gradle 8.13** (or Android Studio with Gradle 8.13+)

### 1. Download Required Fonts
The app references three Google Fonts in `app/src/main/res/font/` that are fetched at build time in CI:
- `outfit_semibold.ttf` (Outfit 600)
- `plus_jakarta_sans_medium.ttf` (Plus Jakarta Sans 500)
- `manrope_regular.ttf` (Manrope 400)

You can download them automatically with the same Python snippet used in `.github/workflows/build.yml`:

```bash
mkdir -p app/src/main/res/font
python3 - << 'PYEOF'
import re, urllib.request
fonts = [
    ("Outfit:wght@600", "app/src/main/res/font/outfit_semibold.ttf"),
    ("Plus+Jakarta+Sans:wght@500", "app/src/main/res/font/plus_jakarta_sans_medium.ttf"),
    ("Manrope:wght@400", "app/src/main/res/font/manrope_regular.ttf"),
]
for fam, out_path in fonts:
    css_url = f"https://fonts.googleapis.com/css2?family={fam}"
    req = urllib.request.Request(css_url, headers={"User-Agent": "curl/8.0"})
    css = urllib.request.urlopen(req, timeout=20).read().decode("utf-8")
    urls = re.findall(r"url\((https://[^)]+\.ttf)\)", css)
    urllib.request.urlretrieve(urls[-1], out_path)
    print(f"Downloaded {out_path}")
PYEOF
```

### 2. Build the APK

```bash
# Debug build
./gradlew assembleDebug

# Minified Release build (signed with debug keystore by default in app/build.gradle.kts)
./gradlew assembleRelease
```

The release APK is generated under `app/build/outputs/apk/release/`.

### 3. Run Unit Tests

```bash
./gradlew testDebugUnitTest
```

---

## Permissions

| Permission | Purpose |
| :--- | :--- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Streaming, search, InnerTube requests, and AI feed updates |
| `WAKE_LOCK`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Uninterrupted background audio playback and media controls |
| `FOREGROUND_SERVICE_DATA_SYNC` | Background offline video/audio downloads |
| `POST_NOTIFICATIONS` | Playback and download status notifications on Android 13+ |
| `RECORD_AUDIO` | Voice search input (`VoiceSearchButton`) |

---

## CI/CD

GitHub Actions (`.github/workflows/build.yml`) runs on pushes and pull requests to `main` / `master` (and manual `workflow_dispatch`):
1. Configures JDK 17, Android SDK 36, and Gradle 8.13.
2. Downloads the required Google Fonts into `app/src/main/res/font/`.
3. Builds the minified Release APK (`gradle assembleRelease --no-daemon`).
4. Uploads the artifact as `PlayTube-Release-APK`.
