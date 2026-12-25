# Momo — Cozy Focus, Habits & Companion App

Momo is a calm, claymation-inspired Android focus and wellness app built with **Kotlin** and **Jetpack Compose (Material 3)**. Rather than keeping its mascot inside a rigid box or circular frame, Momo lives directly inside an atmospheric room that shifts with the time of day, unlocks cozy decor as you progress, reacts with crisp 60fps squash-and-stretch animations and particle bursts when tapped, and supports both cloud-synced Google accounts and an offline Guest Mode.

<p align="center">
  <img src="docs/demo.gif" alt="Momo Demo Reel" width="320" />
</p>

<p align="center">
  <a href="docs/momo_demo_reel.mp4"><strong>▶ Watch full 1080×1920 Demo Reel (with music)</strong></a>
</p>

| Home (Light) | Home (Dark) | Focus Timer | Habits & Wellness | Statistics | Momo Buddy |
| :---: | :---: | :---: | :---: | :---: | :---: |
| ![Home Light](docs/screen_home.png) | ![Home Dark](docs/screen_home_dark.png) | ![Focus Timer](docs/screen_focus.png) | ![Habits](docs/screen_habits.png) | ![Stats](docs/screen_stats.png) | ![Momo Buddy](docs/screen_momo_ai.png) |

---

## Key Features

- **Living Cozy Room & Frameless Companion** — Transparent-alpha claymation action sequences (`wave`, `focus`, `water`, `celebrate`, `think`) with cached `ImageBitmap` swaps, GPU-layer breathing/tilt/float motion, haptic tap reactions, and a room that shifts lighting from Morning Sun to Starlit Night while unlocking 6 progress-based decor items.
- **Pomodoro Focus Timer (Foreground Service)** — Background-safe countdown timer with live notification controls and customizable Pomodoro / Short Break / Long Break durations.
- **Multi-Track Ambient Sound Mixer** — Stream and cache 10 curated nature & piano MP3 recordings (offline-cached after first play via OkHttp + MP3 header validation). Blend up to 3 layers with independent sliders, built-in presets, and custom saved recipes.
- **Gentle / Low-Energy "Rest Day" Mode** — Protect your streak on tired days with shrunk hydration goals and softer 10-minute starter sprints.
- **Habits, Mood & Hydration Tracking** — Daily habit streaks, mood check-ins, quick water logging with celebratory character reactions, and optional local reminders.
- **Personal Energy Patterns & Weekly AI Insights** — On-device analytics correlating your best focus soundscape, peak time-of-day window, and hydration habits, paired with Gemini-powered weekly summaries.
- **Voice Brain Dump → Tiny Plan** — Permission-free speech dictation (via `RecognizerIntent`) + text fallback processed by Gemini into one calm starter step you can launch immediately or save to today's plan.
- **Live Silent Co-Focus Rooms** — Real-time Firestore-backed quiet rooms with shareable codes, status badges, and silent waves—strictly zero chat and zero fake bots.
- **Interactive Home Screen Widget** — Displays live streak, water count, gentle-day status, and minute-throttled focus timer progress, complete with a `+1 Water` broadcast pill and direct Focus tab shortcut.

---

## Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3, Adaptive Navigation (`NavigationBar` / `NavigationRail`)
- **State & Concurrency:** ViewModel, Kotlin Coroutines & Flow (`StateFlow`, `collectAsStateWithLifecycle`, minute-throttled derived flows)
- **Authentication:** Firebase Auth + Google Sign-In via Jetpack `CredentialManager`
- **Database:** Cloud Firestore (named database configured via `R.string.firestore_database_id`) with zero-trust security rules
- **Generative AI:** Firebase AI Logic (`Firebase.ai` with Gemini) — zero embedded API keys
- **Security:** Firebase App Check (Play Integrity / reCAPTCHA & Debug provider support)
- **Background & System APIs:** Foreground Service (`FocusTimerService`), `AppWidgetProvider`, `RecognizerIntent`, OkHttp audio caching, Android Notifications
- **Testing:** JUnit 4, Kotlinx Coroutines Test, Robolectric (SDK 36), Compose UI Test

---

## Architecture Overview

Momo uses a lightweight MVVM + Repository architecture designed for clean separation and testability:

- **`MomoDataSource` Interface**
  - `MomoRepository` — Real-time Firestore listeners (`callbackFlow` / `snapshots()`) and transactional updates scoped strictly to the signed-in user.
  - `LocalGuestMomoDataSource` — Full offline Guest Mode persistence backed by `SharedPreferences`, allowing immediate exploration without sign-in.
- **`CoFocusRepository`** — Dedicated Firestore listener and owner-validated writes under `coFocusRooms/{roomCode}/members/{userId}` reading the database ID from Android resources (`R.string.firestore_database_id`).
- **`MomoAiRepository`** — Structured Gemini prompts via Firebase AI Logic for planning chat, weekly insights, and Voice Brain Dump breakdowns.
- **`MomoViewModel` & `TimerServiceBridge`** — Central state container decoupling `FocusTimerService` behind the `TimerServiceBridge` interface so timer and state logic remain unit-testable on the JVM.
- **Security Rules (`firestore.rules`)** — Default-deny rules enforcing ownership checks, strict field allowlists, server-timestamp validation, bounded numeric ranges, and exact enum parity with Kotlin models (`WardrobeAccessory`: `SPROUT`, `BOW`, `NONE`).

```text
app/src/main/java/com/example/
├── core/          # Preferences, DateUtils, EnergyInsightsEngine, AmbientSoundPlayer/Mixer, FocusTimerService, Auth/AppCheck helpers
├── data/          # Models, MomoDataSource, MomoRepository, LocalGuestMomoDataSource, CoFocusRepository, MomoAiRepository
├── ui/
│   ├── components/# MomoDynamicAvatar (cached ImageBitmap 60fps engine), MomoLivingRoomStage, Sheets, Nav bars
│   ├── screens/   # SplashWelcome, HomeDashboard, FocusTimer, HabitsWellness, StatisticsProgress, MomoAiBuddy
│   ├── theme/     # Material 3 multi-pastel palettes, typography, shapes
│   └── viewmodel/ # MomoViewModel & TimerServiceBridge
└── widget/        # MomoAppWidgetProvider (interactive +1 Water & Focus shortcut)
```

---

## Building Locally (Outside Google AI Studio)

To compile and run this project locally in Android Studio or via CLI, make sure the following environment-specific files are present:

1. **`app/google-services.json`** — Download from your Firebase Console for the `com.aistudio.momofocus.vkwxpm` (or your own) application ID. Enable **Google Sign-In**, **Cloud Firestore**, **Firebase AI Logic**, and **App Check**.
2. **Firestore Database ID Resource** — Ensure `app/src/main/res/values/firebase_applet_config.xml` defines:
   ```xml
   <resources>
       <string name="firestore_database_id" translatable="false">YOUR_DATABASE_ID</string>
   </resources>
   ```
3. **Gradle Wrapper** — Standard `gradlew`, `gradlew.bat`, and `gradle/wrapper/` files matching your local JDK (JDK 17+ recommended, Java 11 bytecode target).
4. **Signing Config** — Provide `debug.keystore` at the project root (or adjust `signingConfigs` in `app/build.gradle.kts` for your local keystore). For release builds, set `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables.
5. **Deploy Firestore Rules** (optional for live backend):
   ```bash
   firebase deploy --only firestore:rules
   ```

### Run Tests & Build

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

---

## Audio Attribution

Ambient focus recordings are streamed and cached locally from Creative Commons / public-domain Wikimedia Commons MP3 transcodes. See `AmbientSound` in `app/src/main/java/com/example/core/AmbientSoundPlayer.kt` for track details and license notes.

Promo reel background music: *"Soft Corporate"* by MusicLFiles (`filmmusic.io`, CC BY 4.0).
