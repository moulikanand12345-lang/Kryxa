# Kryxsa

**Kryxsa** is an Android routine tracker, gamified calendar, and language-learning app built with Kotlin, Jetpack Compose, Material 3, Firebase, and a custom black, charcoal grey, and crimson obsidian aesthetic.

## Features

- **Obsidian Crystal Video Login & Google Sign-In**
  - Full-bleed looping MP4 background video (`login_bg_loop.mp4`) depicting crimson energy conduits charging a black obsidian crystal with red lightning and detonation.
  - Passwordless authentication via Jetpack Credential Manager (`GetSignInWithGoogleOption` & `GetGoogleIdOption`) and Firebase Auth.
- **Streak Goal Crystal (`StreakGoalCrystal.kt`)**
  - Interactive Jetpack Compose `Canvas` visualization where each streak day channels glowing red energy pulses down circuit conduits into a faceted black crystal.
  - Configurable streak goal tiers (`3d`, `7d`, `14d`, `30d`), crackling red lightning arcs, and a multi-stage fire, shockwave, shard, and spark explosion upon completing the goal.
- **Focus Home & Swipeable Action Deck (`FocusHomeScreen.kt`)**
  - Daily progress bar, collapsible quick-week date switcher, routine block CRUD, and a swipeable "What's Next Right Now" deck unifying pending routines, calendar events, and due flashcards.
- **Gamified Calendar (`GamifiedCalendarView.kt`, `CalendarScreen.kt`)**
  - Monthly grid with connected crimson streak chain ribbons, custom canvas icons (`StreakFlameCanvasIcon`, `RoutineShieldCanvasIcon`, `MilestoneStarCanvasIcon`), animated milestone pulse beacons, and AI-assisted study slot scheduling.
- **Language Learning Studio (`LearnScreen.kt`, `GeminiPolyglotService.kt`)**
  - **Flashcards**: Contextual 5-card pack generator, spaced-repetition rating (`Again`, `Good`, `Mastered`), and 3D card flip animations.
  - **Night Storyteller**: Bilingual bedtime mini-stories weaving together practiced vocabulary and completed daily routines.
  - **Language Coach**: Multi-turn streaming tutor adapted to the learner's target language, proficiency level, and schedule.
- **Lenis Smooth Motion Engine (`LenisEngine.kt`)**
  - Custom Compose motion layer implementing normalized exponential deceleration curves (`ExpoOut`, `ExpoInOut`), frame-rate-independent `withFrameNanos` exponential damping, inertial scroll flings, and screen/tab transitions.

## Visuals, Screenshots & Video Demos

> *Kryxsa features a high-fidelity cinematic black, grey, and crimson palette with live 60fps canvas animations, frosted liquid glass, and particle lighting.*

### Looping Video Demo

<div align="center">

https://github.com/user-attachments/assets/login_bg_loop.mp4

```
Source: app/src/main/res/raw/login_bg_loop.mp4 (971 KB MP4)
```

<video src="app/src/main/res/raw/login_bg_loop.mp4" width="340" controls autoplay loop muted playsinline></video>

*▶️ **Obsidian Crystal Charging Loop**: Looping 60 FPS video displaying crimson energy conduits surging into the faceted obsidian crystal with red lightning arcs and explosive detonation bursts.*

</div>

### Screenshots & Feature Showcase

| Screen / Feature | Visual Showcase |
| :--- | :--- |
| **Streak Crystal & Detonation Engine**<br>• Interactive Jetpack Compose `Canvas`<br>• Red lightning conduits and node glow<br>• Multi-stage fire, shockwave, and shard blast | <img src="app/src/main/res/drawable/img_preview_crystal.jpg" width="460" alt="Kryxsa Streak Goal Crystal" /> |
| **Focus Dashboard & Liquid Glass Dock**<br>• Real-time routine tracking & streak count<br>• Swipeable action deck (routines + events + cards)<br>• Frosted liquid glass surface with specular edge light | <img src="app/src/main/res/drawable/img_preview_dashboard.jpg" width="460" alt="Focus Dashboard & Action Deck" /> |
| **Language Studio & AI Flashcards**<br>• 5-card contextual drill pack generator<br>• Spaced-repetition mastery ratings (`Again`, `Good`, `Mastered`)<br>• Bilingual night stories woven with practiced words | <img src="app/src/main/res/drawable/img_preview_learn.jpg" width="460" alt="Language Studio & Flashcards" /> |
| **Crimson Atmosphere Login**<br>• Full-bleed atmospheric art underneath looping video<br>• One-tap Google Sign-In with Credential Manager<br>• Glassmorphic video play/pause control toggle | <img src="app/src/main/res/drawable/img_crimson_login_art.jpg" width="460" alt="Crimson Login Atmosphere" /> |
| **Bedtime Story Night Atmosphere**<br>• Starlit celestial canvas for nightly bilingual reader<br>• Vocabulary comprehension and audio-assisted review | <img src="app/src/main/res/drawable/img_story_night_sky.jpg" width="460" alt="Bedtime Story Atmosphere" /> |

### Recording Your Own App Demo (GIF/Video)
To capture a live screen recording or screenshot of Kryxsa from the Android Studio Emulator or physical device:
1. **Screen Recording (via ADB):**
   ```bash
   adb shell screenrecord /sdcard/kryxsa_demo.mp4
   # Press Ctrl+C to stop recording after demonstrating swiping tabs, routines, and the shop
   adb pull /sdcard/kryxsa_demo.mp4 ./kryxsa_demo.mp4
   ```
2. **Screenshots:**
   ```bash
   adb shell screencap -p /sdcard/screenshot.png
   adb pull /sdcard/screenshot.png ./screenshot.png
   ```

## Tech Stack

- **Language & UI**: Kotlin `2.4.21`, Jetpack Compose (BOM `2024.09.00`), Material 3, Navigation Compose `2.8.9`
- **Build System**: Gradle `9.3.1`, Android Gradle Plugin `9.1.1`, `compileSdk` / `targetSdk` `36`, `minSdk` `24`, JDK `21` (Java `11` target)
- **Backend & Auth**: Firebase BoM `35.1.0` (Cloud Firestore, Firebase Auth, Firebase AI Logic, Firebase App Check), Jetpack Credential Manager `1.5.0`, Google Identity `1.1.1`
- **Testing**: JUnit 4, Robolectric `4.16.1`, Kotlin Coroutines Test, Firebase Rules Unit Testing (`firestore.test.js`)

## Project Structure

```text
├── .github/workflows/
│   └── android-build.yml          # GitHub Actions CI workflow (tests + debug APK + optional release AAB)
├── app/
│   ├── build.gradle.kts           # App module Gradle config, dependencies, and signing configs
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/
│       │   ├── MainActivity.kt
│       │   ├── ai/                # Firebase AI Logic service (vocab, smart slots, stories, tutor)
│       │   ├── auth/              # Credential Manager Google Sign-In & sign-out helpers
│       │   ├── data/              # Firestore repository & real-time snapshot flows
│       │   ├── firebase/          # App Check initialization & Firestore error diagnostics
│       │   ├── model/             # Domain models & UiState sealed interface
│       │   ├── ui/
│       │   │   ├── auth/          # Looping video login screen
│       │   │   ├── components/    # GamifiedCalendarView, StreakGoalCrystal, shared dialogs
│       │   │   ├── motion/        # LenisEngine easing, damp interpolators, and fling physics
│       │   │   ├── screens/       # FocusHomeScreen, CalendarScreen, LearnScreen
│       │   │   └── theme/         # Black, Charcoal Grey & Crimson ColorScheme + Typography
│       │   └── util/              # API 24-compatible ISO date & calendar grid helpers
│       └── res/
│           ├── drawable/          # Kryxsa obsidian logo & background artwork
│           ├── font/              # Space Grotesk, Plus Jakarta Sans, JetBrains Mono
│           ├── mipmap-*/          # Adaptive & legacy launcher icons
│           └── raw/               # Looping crystal login MP4 video
├── firebase-blueprint.json        # Firestore schema blueprint
├── firestore.rules                # Zero-trust owner-scoped Firestore security rules
├── firestore.test.js              # Emulator test suite for Firestore security rules
└── gradle/libs.versions.toml      # Centralized dependency version catalog
```

## Local Setup & Build

### Prerequisites

- **JDK 21** (Android Gradle Plugin 9.x / Gradle 9.3.1)
- **Android SDK** with Platform `36` (`compileSdk = 36`)
- Valid `app/google-services.json` (and `app/src/main/res/values/firebase_applet_config.xml`) configured for your Firebase project

### Build & Run Commands

1. Ensure the debug keystore is available (decoded from `debug.keystore.base64` if `debug.keystore` is not already present):
   ```bash
   [ -f debug.keystore ] || base64 -d debug.keystore.base64 > debug.keystore
   ```
2. Run unit & Robolectric tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
3. Build the Debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
   The generated APK is output to `app/build/outputs/apk/debug/app-debug.apk`.

### Testing Firestore Security Rules

With the Firebase Firestore emulator running on `127.0.0.1:8085`:
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

## GitHub Actions CI

The workflow at `.github/workflows/android-build.yml` runs automatically on pushes and pull requests to `main` / `master` (and via `workflow_dispatch`):

- Restores `debug.keystore` from `debug.keystore.base64`
- Runs `./gradlew testDebugUnitTest --no-daemon` and uploads test reports
- Builds `./gradlew assembleDebug --no-daemon` and uploads the `app-debug.apk` artifact
- Optionally builds a signed release AAB (`./gradlew bundleRelease`) on manual dispatch or `v*` tags when release keystore secrets (`RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) are configured in repository secrets
- Disclaimer-the use of AI.i used ai in this text because english is not my first language
