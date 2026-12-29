<div align="center">

<img src="docs/logo.png" width="96" alt="Sway logo" />

<h1>Aryan Kumar Gupta | Sway</h1>

**An offline-first Android workspace for daily notes, goals, tasks, and scheduling — built with Kotlin, Jetpack Compose, and Room.**

<p>
  <img src="https://img.shields.io/badge/Android-API%2024%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android API 24+" />
  <img src="https://img.shields.io/badge/Compile%20SDK-37-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Compile SDK 37" />
  <img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.4.21" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.06.01-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Room-2.7.0-003B57?style=for-the-badge&logo=sqlite&logoColor=white" alt="Room 2.7.0" />
</p>

*Plan your day, your way.*

<p>
  <a href="https://github.com/aryankumar-04/sway-lifestyle-app/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest%20APK-6C47FF?style=for-the-badge&logo=github&logoColor=white" alt="Download Latest APK" />
  </a>
</p>

</div>

---

<a id="table-of-contents"></a>
## 📑 Table of Contents

- [About The Project](#about-the-project)
- [Key Features](#key-features)
- [How It Works](#how-it-works)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Install the APK](#install-the-apk)
- [Contributing](#contributing)
- [Contact & Connect](#contact--connect)

---

<a id="about-the-project"></a>
## 💡 About The Project

### For Users

**Sway** brings your daily notes, habits and goals, to-do lists, and schedule together in one calm, fast Android app. Everything lives directly on your phone — there are no accounts, no sign-in walls, no cloud sync delays, and no internet permission required.

On first launch, Sway welcomes you with a name setup and an optional one-time prompt for local reminder permissions (Notifications on Android 13+, Alarms & reminders on Android 12+). Everything stays on your device — there is no cloud account or internet access required.

### For Developers

Sway is a single-module native Android project (`com.aistudio.sway.kvrxqp`) written entirely in Kotlin using Jetpack Compose and Material 3. It follows a unidirectional MVVM architecture with:

- **Zero network permissions:** `AndroidManifest.xml` declares no `INTERNET` permission — only `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, and `RECEIVE_BOOT_COMPLETED` for local offline reminders, the focus timer notification, and rescheduling after reboot or permission changes. All data is stored locally in Room SQLite (`sway_offline.db`) and DataStore Preferences (`sway_settings`).
- **State-driven navigation:** Five top-level tabs (`Create`, `Notes`, `Goals`, `Tasks`, `Calendar`) and full-screen editors/overlays are driven by Compose state and `BackHandler` inside `SwayApp.kt`.
- **Thoughtful mobile polish:** Edge-to-edge layout with `adjustResize` keyboard handling, `Inter` variable font, light/dark (Charcoal)/system theme switching, optional haptics, animated Android 12+ splash screen (`core-splashscreen`), GPU-friendly floating bottom nav pill animations, reduced shadows on low-RAM devices, system remove-animations awareness, and a Baseline Profile.

---

<a id="key-features"></a>
## ✨ Key Features

### ➕ Create
- **Personalized dashboard** showing a greeting with your display name, today's date, quick access to Search, and Profile & Settings.
- **Hero creation tiles** for jumping straight into a new **Note** or **Task**.
- **Profile Setup progress card** tracking 5 onboarding milestones: setting your name, writing a note, completing a task, adding a goal, and scheduling an event.
- **Quick Actions strip** to launch a new Notebook or Event *(Camera and Audio tiles currently show a "Coming soon" notice)*.
- **Notifications bell** opening the **Upcoming Reminders** view to inspect or turn off scheduled task, event, and goal reminders.
- **Quick Idea capture box** for zero-latency ideas (up to 200 characters) saved directly into your `Ideas` notebook with the `Quick Idea` tag.
- **Recent Activity feed** (latest 3 items with a **See All** view), **2×2 Note Templates** (`Meeting Notes`, `Study Plan`, `Daily Journal`, `To-Do List`), and a **Daily Quote** card shuffling through curated quotes.
- **Double-tap shortcut:** tapping the already-active `Create` tab opens the **Quick Create** sheet (`Note`, `Task`, `Event`, `Goal`).

### 📝 Notes
- **Browse filters:** `Shortcut`, `Tags`, `Recent`, and `Shared` *(the Shared filter displays a notice explaining that Sway keeps notes private and offline)*.
- **Daily Notes & Pinned grid** with 4 color-tinted card themes (`lavender`, `blue`, `pink`, `yellow`), date badges, tags, and subtle vector watermarks.
- **Notebooks summary** with item counts for `Personal`, `College`, `Work`, `Ideas`, and any custom notebook you create.
- **Recently Edited list** showing the 3 most recently updated notes with relative timestamps.
- **Full Note Editor** supporting titles (up to 100 chars), auto-growing multiline bodies (up to 4,000 chars) with cursor `BringIntoView`, notebook chips, tags (up to 32 chars), preset or **custom card colors**, **Pin** and **Shortcut** toggles, delete with **Undo** snackbar, and a top-bar **Save** action when the keyboard is open.

### 🎯 Goals
- **Period filter pills** for `Weekly`, `Daily`, and `Monthly` views.
- **Period Goal summary card** with a striped gradient progress bar (`Task X/Y`).
- **Daily Activity card** displaying a segmented day-bucket bar and Sunday–Saturday task counts.
- **My Goals preview** (top 3 plus a **See All** screen with a FAB), a **Goal Details** screen with milestones & logs, and a **Goal Editor** with title, goal type, units, active days, repeating **Goal Reminders** (preset or custom time), numeric target, icon options, and preset or custom tint colors *(the Invite button currently shows a "Coming soon" notice)*.
- **Focus Time card** with a vertical bar chart; tapping it opens the **Focus Time** sheet with a live countdown **Focus Timer** (with ongoing notification pause/resume/stop controls) and manual session logging presets.
- **Current Streak card** counting consecutive days with at least one completed task, plus Sun–Sat checkmarks.
- **Achievements row** unlocking `Early Bird` (task completed before 8 AM), `Task Master` (50 completed tasks), and `Deep Focus` (10 hours / 600 minutes logged).

### ✅ Tasks
- **Status filter pills:** `All`, `To Do`, `In Progress`, and `Done`.
- **Completion summary card** (`X of Y done`) and a **Weekly Progress** vertical bar chart showing Sunday–Saturday completions.
- **Grouped task lists** for `Today` (pending due today, overdue, or undated), `Upcoming` (future due dates), and `Completed` (strikethrough styling), each with 48dp touch-target checkboxes.
- **Task Editor** with title, status selector (`To Do` / `In Progress` / `Done` plus custom statuses), Material 3 date and time pickers respecting the device's 12h/24h setting, **Task Reminders** (preset or custom offset), label chips (`High Priority`, `Medium`, `Design`, `Meeting`, `Study`, `Work` plus custom labels), pinning, and preset or custom tint colors.

### 📅 Calendar
- **Material 3 Date Picker** trigger plus a horizontal **10-day date strip** (`-3` to `+6` days around the selected date).
- **Combined chronological timeline** merging scheduled Events, diagonal-striped **Break** cards, and pending Tasks (marked `Due`), formatted in your system 12h/24h preference.
- **Day Summary card** showing counts for `Events`, `Breaks`, and `Focus` blocks.
- **Upcoming Events list** previewing the next 6 non-break events, with **See All** jumping straight to the first upcoming day.
- **Event Editor** with title, date picker, start/end time pickers (validating end time after start time), multiline notes (up to 1,000 chars), mutually exclusive **Focus Block** and **Mark as Break** toggles, **Event Reminders** (preset or custom offset), and preset or custom tint colors.

### 🔍 Across the App
- **Global Search overlay** with full-width input, trailing clear/search actions, and 300ms debounced filtering across notes (title/body/tag), tasks (title/tag), and events (title/notes).
- **Sort options sheet** (`Newest first`, `Oldest first`, `Title A–Z`) and **Undo** snackbars on item deletion.
- **Permissions & Reminders:** One-time post-onboarding prompt for **Notifications** (Android 13+) and **Alarms & reminders** (Android 12+), asked again only when needed (e.g., enabling a reminder). Denied notifications keep reminders **Off** with a toast; denied exact alarms fall back to approximate timing with a notice; granting either later automatically reschedules pending reminders. All notifications use a monochrome white Sway silhouette (`ic_stat_sway`) tinted with Sway purple (`#6B4EFF`).
- **Long-press multi-select** across notes, tasks, goals, and events for bulk delete with confirmation.
- **Full Settings screen** for editing your profile name, bio, and cropped avatar photo (`PhotoCropEditorScreen`), switching themes (`System` / `Light` / `Dark`), configuring week start day, time format, start screen, and haptics, exporting/importing local JSON backups, or deleting all data.
- **Floating capsule bottom navigation** with GPU alpha/scale pill transitions and contextual FAB on `Notes`, `Tasks`, and `Calendar` (automatically hidden while the keyboard is open).

---

<a id="how-it-works"></a>
## ⚙️ How It Works

Sway runs 100% locally on your device. User actions flow from Compose screens to `SwayViewModel`, which dispatches writes through `SwayRepository` onto `Dispatchers.IO` and recomputes dashboard statistics and debounced search results on `Dispatchers.Default`. Room and DataStore emit reactive `Flow` updates back to the UI as `StateFlow` slices.

```mermaid
flowchart LR
    UI["Compose UI Screens<br/>(Create, Notes, Goals, Tasks, Calendar)"]
    VM["SwayViewModel<br/>(StateFlow slices, 300ms debounced search)"]
    STATS["SwayStats & DateUtils<br/>(Pure Kotlin calculations)"]
    REPO["SwayRepository<br/>(Dispatchers.IO)"]
    DB[("Room SQLite<br/>sway_offline.db")]
    PREFS[("DataStore Preferences<br/>sway_settings")]
    ALARM["SwayAlarmScheduler & Receivers<br/>(Local reminders & focus timer)"]

    UI -- "User actions" --> VM
    VM -- "Derived metrics" --> STATS
    VM -- "CRUD & settings" --> REPO
    REPO <--> DB
    REPO <--> PREFS
    VM -- "Schedule / reschedule" --> ALARM
    ALARM -- "Boot / permission change" --> REPO
    DB -- "Reactive Flows" --> VM
    PREFS -- "Theme & profile" --> VM
    VM -- "UI State" --> UI
```

---

<a id="tech-stack"></a>
## 🛠️ Tech Stack

<p>
  <a href="https://skillicons.dev">
    <img src="https://skillicons.dev/icons?i=androidstudio,kotlin,gradle,sqlite" alt="Android Studio, Kotlin, Gradle, SQLite" />
  </a>
</p>

| Category | Technology | Purpose |
| :--- | :--- | :--- |
| **Language** | Kotlin `2.4.21` | Primary application and test language |
| **UI Toolkit** | Jetpack Compose (BOM `2026.06.01`) & Material 3 | Declarative UI, theming, icons, pickers, sheets, and adaptive layouts |
| **Lifecycle & State** | Lifecycle Runtime/Compose/ViewModel `2.8.7`, Activity Compose `1.10.1` | `ViewModel`, `collectAsStateWithLifecycle`, edge-to-edge hosting |
| **Local Database** | Room `2.7.0` (`room-runtime`, `room-ktx`, KSP `2.3.14`) | Offline SQLite persistence for notes, tasks, events, goals, and focus logs |
| **Preferences** | DataStore Preferences `1.1.7` | Storing display name, onboarding completion, theme mode, and app settings |
| **Concurrency** | Kotlin Coroutines `1.10.2` (`core`, `android`) | Asynchronous DB I/O, background stat computation, and debounced search |
| **Images** | Coil Compose `2.7.0` | Loading bundled avatar and onboarding hero drawables |
| **Splash & Startup** | AndroidX Core KTX `1.18.0`, SplashScreen `1.2.0`, ProfileInstaller `1.4.1` | Android 12+ animated splash screen, static fallback on API ≤ 30, Baseline Profile |
| **Build System** | Gradle `9.3.1`, AGP `9.1.1`, Kotlin Compose Plugin, KSP | Compilation, code generation, R8 minification, and resource shrinking |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2`, Espresso `3.7.0` | Local JVM unit tests, Robolectric tests, and Compose UI test dependencies |

> **Note:** The Gradle configuration includes the `navigation-compose` (`2.8.9`) library (while screen routing in `SwayApp.kt` is currently state-driven with `BackHandler`) as well as commented-out Firebase and networking dependencies (`retrofit`, `okhttp`, `moshi`, `firebase-ai`) that are **not** used in the app. Sway operates completely offline with no `INTERNET` permission.

---

<a id="project-structure"></a>
## 📂 Project Structure

```text
sway-lifestyle-app/
├── .githooks/
│   └── pre-push                               # Git hook running secret & blocked-file checks
├── scripts/
│   └── check-secrets.sh                       # Pre-push secret & blocked-file scanner
├── docs/
│   └── logo.png                               # App logo used in README
├── design/                                    # Reference HTML mockups & notes
├── gradle/
│   ├── libs.versions.toml                     # Centralized dependency version catalog
│   └── wrapper/                               # Gradle 9.3.1 wrapper
├── AGENTS.md                                  # Contributor & agent rules (pre-push, security, build)
├── app/
│   ├── build.gradle.kts                       # Module config, build types & dependencies
│   ├── proguard-rules.pro                     # R8 keep/optimization rules
│   ├── schemas/                               # Exported Room database schemas (v2, v3)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml            # Offline reminder, exact alarm & boot permissions only
│       │   ├── baseline-prof.txt              # Startup & scrolling Baseline Profile
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt            # Splash screen, edge-to-edge & refresh rate setup
│       │   │   ├── data/
│       │   │   │   ├── AvatarImageStore.kt    # Local profile avatar file storage
│       │   │   │   ├── DailyQuotes.kt         # Shuffle deck for daily quotes
│       │   │   │   ├── DateUtils.kt           # Date/time formatting & 12h/24h helpers
│       │   │   │   ├── SwayBackupManager.kt   # Local JSON backup export/import & validation
│       │   │   │   ├── SwayDao.kt             # Room DAO queries & reactive Flows
│       │   │   │   ├── SwayDatabase.kt        # Room database (sway_offline.db)
│       │   │   │   ├── SwayEntities.kt        # Note, Task, Event, Goal, Milestone & Focus entities
│       │   │   │   ├── SwayPreferences.kt     # DataStore preferences (sway_settings)
│       │   │   │   ├── SwayProfileDraft.kt    # Unsaved profile change detection helpers
│       │   │   │   ├── SwayRepository.kt      # IO data layer unifying Room & DataStore
│       │   │   │   ├── SwaySaveRules.kt       # Shared save-button validation rules
│       │   │   │   └── SwayStats.kt           # Pure-Kotlin streaks, buckets & achievements
│       │   │   ├── notifications/
│       │   │   │   ├── SwayAlarmReceiver.kt   # Reminder & focus timer notification actions
│       │   │   │   ├── SwayAlarmScheduler.kt  # Exact/inexact alarms, channels & ic_stat_sway builders
│       │   │   │   └── SwayBootReceiver.kt    # Reschedules alarms on boot, time & permission changes
│       │   │   └── ui/
│       │   │       ├── SwayApp.kt             # App shell, tabs, permission flows, overlays & toasts
│       │   │       ├── SwayUiModels.kt        # UI state models, tabs & filter enums
│       │   │       ├── SwayViewModel.kt       # StateFlows, search debounce & actions
│       │   │       ├── components/
│       │   │       │   ├── ColorPickerSheet.kt      # Custom HSV color picker sheet
│       │   │       │   ├── CustomOptionDialogs.kt   # Custom status, label, activity & reminder dialogs
│       │   │       │   ├── SwayBottomNav.kt         # Floating 5-tab capsule bottom nav
│       │   │       │   ├── SwayComponents.kt        # Shared cards, bars, chips & helpers
│       │   │       │   ├── SwayFieldStyle.kt        # Shared outlined field styling
│       │   │       │   ├── SwaySelectionComponents.kt # Multi-select bars & badges
│       │   │       │   ├── SwayTapBubble.kt         # Subtle tap ripple feedback modifier
│       │   │       │   └── SwayToast.kt             # Top info/error & bottom undo toasts
│       │   │       ├── screens/
│       │   │       │   ├── CalendarScreen.kt        # 10-day strip, timeline & upcoming events
│       │   │       │   ├── CreateScreen.kt          # Home hub, quick idea, templates & quotes
│       │   │       │   ├── GoalDetailsScreen.kt     # Goal progress, milestones & logs
│       │   │       │   ├── GoalsScreen.kt           # Period goal, focus chart, streaks & badges
│       │   │       │   ├── NotesScreen.kt           # Filters, daily notes, pinned & notebooks
│       │   │       │   ├── OnboardingScreen.kt      # First-run welcome & name setup
│       │   │       │   ├── PhotoCropEditorScreen.kt # Avatar pan/zoom/rotate cropper
│       │   │       │   ├── PhotoCropMath.kt         # Pure-Kotlin crop math helpers
│       │   │       │   ├── SearchAndLists.kt        # Global search, recent activity & all goals
│       │   │       │   ├── SettingsScreen.kt        # Profile, theme, preferences, backup & wipe
│       │   │       │   ├── SwayEditors.kt           # Note, Task, Event & Goal editors
│       │   │       │   ├── SwaySheets.kt            # Quick create, sort & focus timer sheets
│       │   │       │   ├── TasksScreen.kt           # Status filters, weekly chart & task lists
│       │   │       │   └── UpcomingRemindersScreen.kt # Upcoming scheduled reminders list
│       │   │       └── theme/
│       │   │           ├── Color.kt           # Light & Charcoal dark palettes
│       │   │           ├── SwayColorUtils.kt  # Custom color parsing & contrast helpers
│       │   │           ├── SwayHaptics.kt     # Optional haptic feedback helper
│       │   │           ├── SwayMotion.kt      # Motion tokens & reduced-animation support
│       │   │           ├── Theme.kt           # Material 3 theme wrapper
│       │   │           └── Type.kt            # Inter variable font typography scale
│       │   └── res/                           # Launcher icons, ic_stat_sway notification icon, AVD splash, fonts & themes
│       ├── test/java/com/example/             # Unit & Robolectric tests (SwayLogicUnitTest, SwayV11UnitTest, etc.)
│       └── androidTest/java/com/example/      # Instrumented test template
├── benchmark/                                 # Macrobenchmark & Baseline Profile generator module
├── build.gradle.kts                           # Root Gradle build script
├── settings.gradle.kts                        # Project name ("Sway") & module includes
└── gradle.properties                          # Gradle JVM & Android properties
```

---

<a id="getting-started"></a>
## 🚀 Getting Started

### Prerequisites

- **Android Studio** (recent stable release supporting AGP `9.1.1`)
- **JDK 11** or newer (matches `JavaVersion.VERSION_11` in `app/build.gradle.kts`)
- **Android SDK 37** (with build-tools and platform installed; `minSdk` is `24`)

### Clone the Repository

```bash
git clone https://github.com/aryankumar-04/sway-lifestyle-app.git
cd sway-lifestyle-app
```

### Build a Debug APK

```bash
./gradlew :app:assembleDebug
```

The APK is generated under `app/build/outputs/apk/debug/`.

### Run Unit Tests

```bash
./gradlew :app:testDebugUnitTest
```

### Run on a Physical Phone

1. Enable **Developer options** and **USB debugging** on your Android phone (Android 7.0 / API 24 or later).
2. Connect the phone over USB and accept the debugging prompt.
3. Open the project in Android Studio and press **Run**, or install from the terminal:

```bash
./gradlew :app:installDebug
```

### Release Build

For a **local minified release build** (R8 shrinking + resource shrinking enabled, baseline profile included, without needing an upload keystore):

```bash
./gradlew :app:assembleLocalRelease
```

The output APK is written to `app/build/outputs/apk/localRelease/app-localRelease.apk`.

For a signed production release build (requires your own release signing environment configuration):

```bash
./gradlew :app:assembleRelease
```

---

<a id="install-the-apk"></a>
## 📲 Install the APK

1. Open the [**Latest Release**](https://github.com/aryankumar-04/sway-lifestyle-app/releases/latest) page on your Android device.
2. Download the `.apk` file attached to the release.
3. Tap the downloaded file to start installation.
4. If prompted by Android, allow **Install unknown apps** for your browser or file manager.
5. Finish installing and open **Sway** — no account or internet connection is required.

---

<a id="contributing"></a>
## 🤝 Contributing

Contributions, bug reports, and UI/UX suggestions are welcome!

1. Fork the repository.
2. Create a feature branch (`git checkout -b feat/your-feature`).
3. Keep changes focused and follow the existing offline-first Kotlin + Jetpack Compose structure.
4. Run unit tests (`./gradlew :app:testDebugUnitTest`) and verify the app builds (`./gradlew :app:assembleDebug`).
5. Commit your changes with a clear message and open a Pull Request.

---

<a id="contact--connect"></a>
## 📬 Contact & Connect

<div align="center">

**Aryan Kumar Gupta**  
*Software Engineer & AI Enthusiast*

<p>
  <a href="mailto:contact.aryankgupta@gmail.com">
    <img src="https://img.shields.io/badge/Email-contact.aryankgupta%40gmail.com-EA4335?style=for-the-badge&logo=gmail&logoColor=white" alt="Email" />
  </a>
  <a href="https://linkedin.com/in/aryankumargupta04">
    <img src="https://img.shields.io/badge/LinkedIn-aryankumargupta04-0A66C2?style=for-the-badge&logo=linkedin&logoColor=white" alt="LinkedIn" />
  </a>
  <a href="https://github.com/aryankumar-04">
    <img src="https://img.shields.io/badge/GitHub-aryankumar--04-181717?style=for-the-badge&logo=github&logoColor=white" alt="GitHub" />
  </a>
  <a href="https://x.com/aryankumar_04">
    <img src="https://img.shields.io/badge/X-aryankumar__04-000000?style=for-the-badge&logo=x&logoColor=white" alt="X" />
  </a>
</p>

</div>
