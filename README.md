<div align="center">

<img src="docs/logo.png" width="96" alt="Sway logo" />

<h1>Aryan Kumar Gupta | Sway</h1>

**An offline-first Android workspace for daily notes, goals, tasks, and calendar planning.**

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
## 📖 Table of Contents

- [Preview](#preview)
- [About The Project](#about-the-project)
- [Key Features](#key-features)
- [How It Works](#how-it-works)
- [Tech Stack](#tech-stack)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Contributing](#contributing)
- [Contact & Connect](#contact--connect)

---

<a id="preview"></a>
## 📸 Preview

*A quick look across Sway's five main tabs and settings screen.*

<table align="center">
  <tr>
    <td align="center">
      <a href="public/screenshot/01_create.jpg">
        <img src="public/screenshot/01_create.jpg" width="220" alt="01 · Create" />
      </a>
      <br />
      <sub><b>01 · Create</b></sub>
    </td>
    <td align="center">
      <a href="public/screenshot/02_notes.jpg">
        <img src="public/screenshot/02_notes.jpg" width="220" alt="02 · Notes" />
      </a>
      <br />
      <sub><b>02 · Notes</b></sub>
    </td>
    <td align="center">
      <a href="public/screenshot/03_goals.jpg">
        <img src="public/screenshot/03_goals.jpg" width="220" alt="03 · Goals" />
      </a>
      <br />
      <sub><b>03 · Goals</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center">
      <a href="public/screenshot/04_tasks.jpg">
        <img src="public/screenshot/04_tasks.jpg" width="220" alt="04 · Tasks" />
      </a>
      <br />
      <sub><b>04 · Tasks</b></sub>
    </td>
    <td align="center">
      <a href="public/screenshot/05_calender.jpg">
        <img src="public/screenshot/05_calender.jpg" width="220" alt="05 · Calendar" />
      </a>
      <br />
      <sub><b>05 · Calendar</b></sub>
    </td>
    <td align="center">
      <a href="public/screenshot/06_settings.jpg">
        <img src="public/screenshot/06_settings.jpg" width="220" alt="06 · Settings" />
      </a>
      <br />
      <sub><b>06 · Settings</b></sub>
    </td>
  </tr>
</table>

---

<a id="about-the-project"></a>
## ✨ About The Project

### 🎯 For Users

**Sway** keeps your notes, goals, tasks, and schedule in one simple Android app. All data stays directly on your phone.

There are no accounts, no sign-in walls, no ads, and no cloud sync. On first launch, you enter your name and can allow local reminder permissions if you want alerts.

### 💻 For Developers

Sway is a single-app native Android project (`com.aistudio.sway.kvrxqp`, version `1.1.0`) built with Kotlin, Jetpack Compose, and Material 3. It uses a unidirectional MVVM setup backed by Room SQLite (`sway_offline.db`, schema v3) and DataStore Preferences (`sway_settings`).

- **Offline by design:** `AndroidManifest.xml` declares no `INTERNET` permission. It only uses `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, and `RECEIVE_BOOT_COMPLETED` for local reminders and focus timer alerts.
- **State-driven UI:** Five tabs (`Create`, `Notes`, `Goals`, `Tasks`, `Calendar`) and full-screen editors run through Compose state and `BackHandler` in `SwayApp.kt`.
- **Android polish:** Includes edge-to-edge layout with `adjustResize`, the `Inter` variable font, light and neutral Charcoal dark themes, an animated Android 12+ splash screen, optional haptics, reduced-motion support, and a Baseline Profile.

---

<a id="key-features"></a>
## 🚀 Key Features

### Create
- **Personal home hub:** Displays a greeting with your name, today's date, Search, Reminders bell, and Profile & Settings access.
- **Quick creation tiles:** Jump straight into a new **Note** or **Task** from the hero grid.
- **Profile Setup tracker:** Tracks three profile items (photo, name, and description) and hides automatically at 100%.
- **Actions strip:** Opens a new **Notebook** note or a new **Event**.
- **Upcoming Reminders:** The bell button opens the Reminders screen to review or turn off scheduled task, event, and goal reminders.
- **Recent Activity:** Shows your latest 3 items with a **See All** view.
- **Note Templates:** Four starter cards (`Meeting Notes`, `Study Plan`, `Daily Journal`, `To-Do List`) pre-fill the note editor.
- **Daily Quote:** Cycles through a 50-quote offline deck with no repeats until every quote is shown.
- **Tab tap shortcut:** Tapping the active `Create` tab opens the **Quick Create** sheet (`Note`, `Task`, `Event`, `Goal`).

### Notes
- **Browse views:** Filter by `Shortcut`, `Tags`, and `Recent` sub-screens.
- **Pinned and Daily Notes:** Separate **Pinned** section above **Daily Notes**, using the same card layout without duplicates.
- **Notebooks:** Built-in `Personal`, `College`, `Work`, and `Ideas` notebooks with live counts, plus custom notebooks you can rename or delete on long-press (moving their notes to `Personal`).
- **Recently Edited:** Lists your recently updated notes with relative timestamps.
- **Note Editor:** Supports titles (up to 100 chars), multiline bodies (up to 4,000 chars), notebooks, tags (up to 32 chars), priorities (including custom options), preset or custom card colors, **Pin to Notes**, **Add to Shortcut**, and undoable deletion.

### Goals
- **Period filters:** Switch between `Weekly`, `Daily`, and `Monthly` views.
- **Period Goal summary:** Shows completed goals (`Goals X/Y`) and average completion percentage with a striped progress bar.
- **Pinned Goals & My Goals:** Separate **Pinned** section, top preview list, and a full **See All** goals screen.
- **Goal Details:** Track progress, view history logs, delete logs, and manage milestones (add, complete, reorder, delete) for Project goals.
- **Goal Editor:** Supports `Habit`, `Fitness`, `Study/Skill`, and `Project` types; yes/no or numeric targets; custom units and activities; active days mask; repeating reminders (preset or custom time); icons; pinning; and preset or custom card colors.
- **Daily Activity card:** Shows goals-only completed and total counts for any date picked with the date picker, plus a segmented weekday bar.
- **Focus Time:** Displays a bar chart and opens the **Focus Time** sheet with a live countdown **Timer** (15, 25, 45, 60 min presets or custom 1–300 min), ongoing notification controls (pause, resume, stop), **Manual** logging (1–600 min), and **History**.
- **Current Streak:** Tracks consecutive days with goal progress, completed milestones, or focus sessions saved. Rest days with no active goal do not break your streak.
- **Achievements:** Unlocks and permanently keeps `Early Bird` (goal progress before 9 AM on 5 distinct days), `Task Master` (20 goal targets reached), and `Deep Focus` (10 hours / 600 minutes logged).

### Tasks
- **Status filter pills:** Filter by `All`, `To Do`, `In Progress`, `Done`, and any custom status you create.
- **Completion summary:** Shows `X of Y done` with a striped progress bar.
- **Grouped task lists:** Organizes items into `Pinned`, `Overdue`, `Today`, `Upcoming`, `Anytime`, and `Completed`, with 48dp checkbox targets.
- **Weekly Progress chart:** Segmented bar chart showing tasks due (or created if undated) and completed per day, with previous/next week arrows.
- **Task Editor:** Supports title, description (up to 500 chars), due date and time pickers, task reminders (preset or custom offset), built-in and custom statuses, built-in and custom labels, pinning, and preset or custom card colors.

### Calendar
- **Date selection:** Includes a Material 3 Date Picker button and a horizontal date strip around the selected day.
- **Day timeline:** Combines scheduled events, diagonal-striped **Break** cards, and dated tasks in chronological order.
- **Day Summary:** Counts `Events`, `Breaks`, and `Focus Blocks` for the selected day.
- **Upcoming section:** Lists future non-break events with a **See All** action.
- **Event Editor:** Supports title, date, start/end times, notes (up to 1,000 chars), **Focus Block** and **Mark as Break** options, event reminders (preset or custom offset), and preset or custom card colors.

### Settings
- **Profile editor:** Edit display name (up to 30 chars), bio (up to 100 chars), and profile photo with a built-in pan, zoom, and rotate cropper (`PhotoCropEditorScreen`).
- **Appearance:** Switch between `System`, `Light`, and neutral Charcoal `Dark` themes.
- **Preferences:** Choose week start day (`Monday` or `Sunday`), time format (`System`, `12-hour`, `24-hour`), start screen, and toggle haptics.
- **Offline backup & restore:** Export and import single-file JSON backups (format `sway_backup`, schema v2; also imports legacy v1 backups), including data, settings, and profile photo.
- **Delete all data:** Permanently clears all local data and resets the app back to onboarding after confirmation.
- **App version:** Displays the installed app version (`BuildConfig.VERSION_NAME`).

### App-Wide Features
- **Global Search:** Filters across **Notes**, **Tasks**, **Events**, and **Goals** (including milestones) with a 200ms debounce and match highlighting.
- **Local Reminders & Notifications:** One-time post-onboarding prompt for Notifications (Android 13+) and Alarms & reminders (Android 12+), with just-in-time prompts when enabling reminders. Automatically reschedules after reboot, app updates, time/timezone changes, or permission changes. Uses a monochrome Sway notification icon (`ic_stat_sway`).
- **Long-press quick actions & multi-select:** Long-press cards in Notes, Goals, Tasks, and Calendar for quick actions (`Pin`, `Select`, `Delete`) and bulk deletion with confirmation.
- **Sorting & Undo:** Sort sheets (`Newest first`, `Oldest first`, `Title A–Z`) and **Undo** toasts for deletions.
- **Floating capsule navigation:** Animated 5-tab bottom bar that hides automatically when the keyboard is open, plus contextual add buttons on `Notes`, `Goals`, `Tasks`, and `Calendar`.
- **Onboarding & Splash:** First-run welcome screen with name setup and an animated Android 12+ splash screen.
- **Custom color picker:** HSV color picker with live light/dark card preview across editors.

---

<a id="how-it-works"></a>
## 🔄 How It Works

1. You interact with a screen built in Jetpack Compose (`Create`, `Notes`, `Goals`, `Tasks`, `Calendar`, or `Settings`).
2. `SwayViewModel` handles the action, applies search/filtering (`200ms` debounce), and calls `SwayRepository`.
3. `SwayRepository` saves and reads data on `Dispatchers.IO` using Room (`sway_offline.db`) and DataStore (`sway_settings`).
4. `SwayStats` and `DateUtils` calculate streaks, progress bars, charts, and achievements on `Dispatchers.Default`.
5. `SwayAlarmScheduler` schedules local reminder and focus timer alarms, and `SwayBootReceiver` restores them after reboot or time/permission changes.
6. Reactive `Flow` updates push new state back to the UI automatically.

```mermaid
flowchart LR
    UI["Compose UI<br/>(5 Tabs, Editors & Settings)"]
    VM["SwayViewModel<br/>(StateFlow & 200ms Search)"]
    STATS["SwayStats & DateUtils<br/>(Streaks, Charts & Achievements)"]
    REPO["SwayRepository<br/>(Dispatchers.IO)"]
    DB[("Room SQLite<br/>sway_offline.db")]
    PREFS[("DataStore<br/>sway_settings")]
    ALARM["SwayAlarmScheduler<br/>& Receivers"]

    UI -->|"User actions"| VM
    VM -->|"Metrics"| STATS
    VM -->|"CRUD & prefs"| REPO
    REPO <--> DB
    REPO <--> PREFS
    VM -->|"Schedule alarms"| ALARM
    ALARM -->|"Restore after boot"| REPO
    DB -->|"Flows"| VM
    PREFS -->|"Flows"| VM
    VM -->|"UI state"| UI
```

---

<a id="tech-stack"></a>
## 🔧 Tech Stack

<p>
  <a href="https://skillicons.dev">
    <img src="https://skillicons.dev/icons?i=androidstudio,kotlin,gradle,sqlite" alt="Android Studio, Kotlin, Gradle, SQLite" />
  </a>
</p>

| Category | Technology | Purpose |
| :--- | :--- | :--- |
| **Language** | Kotlin `2.4.21` | Primary app and test language |
| **UI Toolkit** | Jetpack Compose (BOM `2026.06.01`), Material 3 | Declarative UI, theming, icons, sheets, and date/time pickers |
| **Lifecycle & State** | Lifecycle `2.8.7`, Activity Compose `1.10.1` | `ViewModel`, lifecycle-aware state collection, edge-to-edge display |
| **Database** | Room `2.7.0` (`room-runtime`, `room-ktx`, KSP `2.3.14`) | Local SQLite storage for notes, tasks, events, goals, logs, milestones, options, and focus sessions |
| **Preferences** | DataStore Preferences `1.1.7` | User profile, theme, sort order, quote deck, timer state, and app settings |
| **Concurrency** | Kotlin Coroutines `1.10.2` | Background DB I/O, stat calculation, and debounced search |
| **Images** | Coil Compose `2.7.0` | Local image loading for profile avatars and onboarding art |
| **Core & Startup** | Core KTX `1.18.0`, SplashScreen `1.2.0`, ProfileInstaller `1.4.1` | Android 12+ splash screen, Android helpers, and Baseline Profile installation |
| **Build & Tooling** | Gradle `9.3.1`, AGP `9.1.1`, Java 11 target | Builds, KSP codegen, R8 minification, and resource shrinking |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2`, Espresso `3.7.0` | Unit tests, Robolectric tests, and instrumented test setup |
| **Benchmarks** | Macrobenchmark `1.5.0`, UI Automator `2.4.1` | Startup/scroll benchmarking and Baseline Profile generation |

---

<a id="project-structure"></a>
## 📂 Project Structure

```text
sway-lifestyle-app/
├── .githooks/
│   └── pre-push                       # Runs secret & blocked-file check before push
├── scripts/
│   └── check-secrets.sh               # Scans tracked files and commits for secrets
├── docs/
│   └── logo.png                       # App logo used in README
├── public/
│   ├── screenshot/                    # App preview screenshots (01–06)
│   └── assets/aistudio/               # Reference assets
├── design/                            # HTML design references & prompt notes
├── gradle/
│   ├── libs.versions.toml             # Dependency version catalog
│   └── wrapper/                       # Gradle 9.3.1 wrapper
├── app/
│   ├── build.gradle.kts               # App module config & build types
│   ├── proguard-rules.pro             # R8 rules
│   ├── schemas/                       # Exported Room schemas (v2, v3)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml    # Local permissions, activity & alarm receivers
│       │   ├── baseline-prof.txt      # Baseline Profile
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt    # Splash screen, edge-to-edge & deep links
│       │   │   ├── data/              # Room DB, DAO, entities, DataStore, backup, quotes, stats
│       │   │   ├── notifications/     # Alarm scheduler, alarm receiver & boot receiver
│       │   │   └── ui/
│       │   │       ├── SwayApp.kt     # App shell, tabs, overlays & permission flow
│       │   │       ├── SwayUiModels.kt
│       │   │       ├── SwayViewModel.kt
│       │   │       ├── components/    # Nav bar, color picker, dialogs, cards, selection, toasts
│       │   │       ├── screens/       # Create, Notes, Goals, Tasks, Calendar, Settings, Editors, Sheets
│       │   │       └── theme/         # Light/Charcoal palettes, typography, motion & haptics
│       │   └── res/                   # Launcher icons, ic_stat_sway, splash AVD, fonts & strings
│       ├── test/                      # JUnit & Robolectric unit tests
│       └── androidTest/               # Instrumented test template
├── benchmark/                         # Macrobenchmark & Baseline Profile generator
├── AGENTS.md                          # Security & Android build rules
├── build.gradle.kts                   # Root Gradle script
├── settings.gradle.kts                # Project modules (:app, :benchmark)
└── gradle.properties                  # Gradle settings
```

---

<a id="getting-started"></a>
## 🏁 Getting Started

### Install the APK

1. Open the [**Latest Release**](https://github.com/aryankumar-04/sway-lifestyle-app/releases/latest) page (`v1.1.0`).
2. Download `Sway-v1.1.0.apk`.
3. Open the downloaded file on your Android phone.
4. If prompted, allow **Install unknown apps** for your browser or file manager.
5. Install and launch **Sway**.

### Requirements

- **Android phone:** Android 7.0 (API 24) or higher.
- **To build from source:**
  - Android Studio supporting AGP `9.1.1`
  - JDK 11 or newer (`JavaVersion.VERSION_11`)
  - Android SDK 37 (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 24`)

### Permissions

Sway declares only three permissions in `AndroidManifest.xml`:

| Permission | Purpose |
| :--- | :--- |
| `POST_NOTIFICATIONS` | Shows task, event, goal, and focus timer notifications on Android 13+. |
| `SCHEDULE_EXACT_ALARM` | Fires reminders at the exact chosen time on Android 12+ (optional; falls back to approximate timing if denied). |
| `RECEIVE_BOOT_COMPLETED` | Reschedules saved reminders after device restart, app update, time change, or permission change. |

Sway does **not** request `INTERNET`, `USE_EXACT_ALARM`, `CAMERA`, or `RECORD_AUDIO`.

### Build From Source

```bash
# Clone the repo
git clone https://github.com/aryankumar-04/sway-lifestyle-app.git
cd sway-lifestyle-app

# Run unit tests
./gradlew :app:testDebugUnitTest

# Build a debug APK (output: app/build/outputs/apk/debug/)
./gradlew :app:assembleDebug

# Install debug build on a connected device
./gradlew :app:installDebug

# Build a local minified release APK (no upload keystore needed)
./gradlew :app:assembleLocalRelease
```

---

<a id="contributing"></a>
## 🤝 Contributing

Contributions, bug reports, and ideas are welcome.

1. Fork the repository.
2. Create a branch (`git checkout -b feat/your-feature`).
3. Keep changes focused and keep the app offline-first (do not add `INTERNET`, `USE_EXACT_ALARM`, `CAMERA`, or `RECORD_AUDIO`).
4. Run `./gradlew :app:testDebugUnitTest` and `./gradlew :app:assembleDebug`.
5. Run `sh scripts/check-secrets.sh` before pushing.
6. Commit your changes and open a Pull Request.

---

<a id="contact--connect"></a>
## 📫 Contact & Connect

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
