package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.ALL_DAYS_MASK
import com.example.data.CustomOptionCategory
import com.example.data.CustomOptionEntity
import com.example.data.DailyQuotes
import com.example.data.DateUtils
import com.example.data.EventEntity
import com.example.data.FocusSessionEntity
import com.example.data.GoalEntity
import com.example.data.GoalLogEntity
import com.example.data.GoalMilestoneEntity
import com.example.data.GoalPeriod
import com.example.data.GoalType
import com.example.data.NoteEntity
import com.example.data.PersistedAchievements
import com.example.data.QuoteDeckState
import com.example.data.SortOrder
import com.example.data.SwayBackupManager
import com.example.data.SwayBackupPayload
import com.example.data.SwayDatabase
import com.example.data.SwayDefaults
import com.example.data.SwayProfileDraft
import com.example.data.SwaySaveRules
import com.example.data.SwayStats
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.data.UserSettings
import com.example.data.WeekStartDay
import com.example.data.PendingAvatarMode
import com.example.notifications.SwayReminderMath
import java.util.Calendar
import kotlin.random.Random
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SwayV11UnitTest {

    // --- 1. Save / Create rules ---

    @Test
    fun saveRules_newEditDirtyTrimmedAndDoubleTap() {
        // New blank disabled, new valid enabled (e.g. template with prefilled text)
        assertFalse(SwaySaveRules.computeCanSave(isNew = true, isValid = false, isDirty = false))
        assertTrue(SwaySaveRules.computeCanSave(isNew = true, isValid = true, isDirty = false))
        assertFalse(SwaySaveRules.computeCanSave(isNew = true, isValid = true, isDirty = true, isSaving = true))

        // Edit requires both valid AND dirty; reverting disables again
        assertFalse(SwaySaveRules.computeCanSave(isNew = false, isValid = true, isDirty = false))
        assertTrue(SwaySaveRules.computeCanSave(isNew = false, isValid = true, isDirty = true))
        assertFalse(SwaySaveRules.computeCanSave(isNew = false, isValid = false, isDirty = true))
        assertFalse(SwaySaveRules.computeCanSave(isNew = false, isValid = true, isDirty = true, isSaving = true))

        // Trimmed comparison ignores leading/trailing spaces
        assertFalse(SwaySaveRules.textDiffers("  Hello  ", "Hello"))
        assertTrue(SwaySaveRules.textDiffers("Hello", "Hello!"))

        // Profile draft also uses trimmed comparison
        assertFalse(
            SwayProfileDraft.isSaveEnabled(
                draftName = "  Aryan  ",
                draftDescription = " Bio ",
                pendingAvatarMode = PendingAvatarMode.KEEP,
                pendingTempPath = null,
                savedName = "Aryan",
                savedDescription = "Bio",
                savedAvatarPath = null,
            ),
        )
    }

    @Test
    fun customNameValidation_enforcesLengthAndCaseInsensitiveUniqueness() {
        val existing = listOf("Personal", "Work", "College")
        assertTrue(SwaySaveRules.validateCustomName("", existing) is SwaySaveRules.CustomNameResult.Invalid)
        assertTrue(SwaySaveRules.validateCustomName("work", existing) is SwaySaveRules.CustomNameResult.Invalid)
        assertTrue(SwaySaveRules.validateCustomName("A".repeat(25), existing) is SwaySaveRules.CustomNameResult.Invalid)
        val ok = SwaySaveRules.validateCustomName("  Side Projects  ", existing)
        assertTrue(ok is SwaySaveRules.CustomNameResult.Valid && ok.cleaned == "Side Projects")
        // Renaming to same name with different case is allowed when editing original
        assertTrue(SwaySaveRules.validateCustomName("WORK", existing, editingOriginalName = "Work") is SwaySaveRules.CustomNameResult.Valid)
    }

    // --- 2. Unified Streaks & Goal Rest-Day Streaks ---

    @Test
    fun unifiedStreak_countsTaskGoalOrFocusAndKeepsTodayGrace() {
        val today = DateUtils.startOfDayMillis()
        val d1 = DateUtils.addDays(today, -1)
        val d2 = DateUtils.addDays(today, -2)

        val days = SwayStats.activeDayStarts(
            tasks = listOf(TaskEntity(title = "T1", status = TaskStatus.DONE.key, completedAt = d1 + 1000L)),
            goalLogs = listOf(GoalLogEntity(goalId = 1L, dateMillis = d2, amount = 1.0)),
            focusSessions = emptyList(),
        )
        assertEquals(2, SwayStats.computeStreakDays(days, today))

        val daysWithFocusToday = SwayStats.activeDayStarts(
            tasks = listOf(TaskEntity(title = "T1", status = TaskStatus.DONE.key, completedAt = d1 + 1000L)),
            goalLogs = listOf(GoalLogEntity(goalId = 1L, dateMillis = d2, amount = 1.0)),
            focusSessions = listOf(FocusSessionEntity(dateMillis = today, durationMinutes = 25)),
        )
        assertEquals(3, SwayStats.computeStreakDays(daysWithFocusToday, today))
    }

    @Test
    fun goalStreak_ignoresRestDays() {
        // Build Mon-Wed-Fri active mask.
        val mon = 1 shl (Calendar.MONDAY - 1)
        val wed = 1 shl (Calendar.WEDNESDAY - 1)
        val fri = 1 shl (Calendar.FRIDAY - 1)
        val mask = mon or wed or fri

        // Pick Friday 2026-12-25
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 25, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val friday = DateUtils.startOfDayMillis(cal.timeInMillis)
        val wednesday = DateUtils.addDays(friday, -2)
        val monday = DateUtils.addDays(friday, -4)
        // Tue & Thu are rest days — skipping them must NOT break the streak!
        val logged = setOf(monday, wednesday, friday)
        val (cur, best) = SwayStats.computeGoalStreaks(logged, mask, friday)
        assertEquals(3, cur)
        assertEquals(3, best)
    }

    // --- 3. Goal Period Totals & Automatic Reset ---

    @Test
    fun goalPeriodTotals_resetAutomaticallyWithoutDeletingHistory() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 28, 12, 0, 0) // Monday
            set(Calendar.MILLISECOND, 0)
        }
        val today = DateUtils.startOfDayMillis(cal.timeInMillis)
        val yesterday = DateUtils.addDays(today, -1)

        val dailyGoal = GoalEntity(
            id = 1L,
            title = "Drink water",
            type = GoalType.HABIT.key,
            period = GoalPeriod.DAILY.key,
            unit = "glasses",
            targetAmount = 8.0,
            startDateMillis = yesterday,
        )
        val logs = listOf(
            GoalLogEntity(id = 1L, goalId = 1L, dateMillis = yesterday, amount = 8.0),
            GoalLogEntity(id = 2L, goalId = 1L, dateMillis = today, amount = 3.0),
        )
        val summary = SwayStats.computeGoalSummary(dailyGoal, logs, emptyList(), GoalPeriod.DAILY, today, WeekStartDay.MONDAY)
        assertEquals(3.0, summary.currentValue, 0.001)
        assertEquals(37, summary.progressPercent)
        assertEquals(2, summary.allLogs.size) // History preserved!
        assertEquals(1, summary.periodLogs.size)
        assertFalse(summary.isComplete)
    }

    @Test
    fun projectGoal_staysVisibleUntilCompleteAndCalculatesMilestones() {
        val today = DateUtils.startOfDayMillis()
        val project = GoalEntity(
            id = 2L,
            title = "Ship Sway v1.1",
            type = GoalType.PROJECT.key,
            period = GoalPeriod.MONTHLY.key,
        )
        val milestones = listOf(
            GoalMilestoneEntity(id = 1L, goalId = 2L, title = "Plan", isDone = true, sortOrder = 0, completedAt = today),
            GoalMilestoneEntity(id = 2L, goalId = 2L, title = "Code", isDone = false, sortOrder = 1),
        )
        val summary = SwayStats.computeGoalSummary(project, emptyList(), milestones, GoalPeriod.DAILY, today, WeekStartDay.MONDAY)
        assertEquals(50, summary.progressPercent)
        assertTrue(summary.isVisibleInPeriod) // Incomplete project visible on Daily tab!

        val (done, total, avg) = SwayStats.computeGoalsTabSummary(listOf(summary))
        assertEquals(0, done)
        assertEquals(1, total)
        assertEquals(50, avg)
    }

    // --- 4. Persistent Achievements ---

    @Test
    fun achievements_stayUnlockedOnceEarned() {
        val persisted = PersistedAchievements(earlyBirdUnlocked = true, taskMasterUnlocked = false, deepFocusUnlocked = true)
        val state = SwayStats.computeAchievements(tasks = emptyList(), totalFocusMinutes = 0, persisted = persisted)
        assertTrue(state.earlyBirdUnlocked)
        assertFalse(state.taskMasterUnlocked)
        assertTrue(state.deepFocusUnlocked)
    }

    // --- 5. Daily Quotes (exact 50, no repeats until all shown) ---

    @Test
    fun dailyQuotes_hasExact50AndNoRepeatsUntilExhausted() {
        assertEquals(50, DailyQuotes.all.size)
        assertEquals("Louis Pasteur", DailyQuotes.all[0].author)
        assertEquals("Benjamin Franklin", DailyQuotes.all[17].author)
        for (i in 18 until 50) {
            assertEquals("Sway", DailyQuotes.all[i].author)
        }

        val rng = Random(42)
        var state = QuoteDeckState()
        val seen = mutableSetOf<Int>()
        val today = DateUtils.startOfDayMillis()
        repeat(50) {
            state = DailyQuotes.drawNext(state, today, rng)
            seen.add(state.currentIndex)
        }
        assertEquals(50, seen.size)
        val lastBeforeReshuffle = state.currentIndex
        state = DailyQuotes.drawNext(state, DateUtils.addDays(today, 1), rng)
        assertTrue(state.currentIndex != lastBeforeReshuffle)
    }

    // --- 6. Search multi-word AND + title-first ranking ---

    @Test
    fun search_matchesAllWordsAndRanksTitleFirst() {
        val tokens = SwayStats.tokenizeQuery("design system")
        assertTrue(SwayStats.matchesAllTokens(tokens, "Review the System for Design"))
        assertFalse(SwayStats.matchesAllTokens(tokens, "Design only"))
        assertTrue(
            SwayStats.titleMatchRank(tokens, "Design System Audit") <
                SwayStats.titleMatchRank(tokens, "Weekly notes"),
        )
    }

    // --- 7. Reminders math ---

    @Test
    fun reminderMath_computesOffsetsAndSkipsPastOrCompleted() {
        val now = DateUtils.epochAtTime(DateUtils.startOfDayMillis(), 8, 0)
        val today = DateUtils.startOfDayMillis(now)

        val upcomingTask = TaskEntity(
            id = 1L,
            title = "Standup",
            dueDateMillis = today,
            dueTimeMinutes = 10 * 60,
            reminderOffsetMinutes = 30,
        )
        val trigger = SwayReminderMath.computeTaskTriggerMillis(upcomingTask, now)
        assertEquals(DateUtils.epochAtTime(today, 9, 30), trigger)

        val doneTask = upcomingTask.copy(status = TaskStatus.DONE.key)
        assertNull(SwayReminderMath.computeTaskTriggerMillis(doneTask, now))

        val event = EventEntity(
            id = 2L,
            title = "Demo",
            dateMillis = today,
            startMinutes = 14 * 60,
            endMinutes = 15 * 60,
            reminderOffsetMinutes = 10,
        )
        assertEquals(DateUtils.epochAtTime(today, 13, 50), SwayReminderMath.computeEventTriggerMillis(event, now))

        val goal = GoalEntity(
            id = 3L,
            title = "Stretch",
            isReminderEnabled = true,
            reminderTimeMinutes = 9 * 60,
            activeDaysMask = ALL_DAYS_MASK,
        )
        assertEquals(DateUtils.epochAtTime(today, 9, 0), SwayReminderMath.computeNextGoalTriggerMillis(goal, now))
    }

    // --- 8. Backup v1.0.1 import & v2 round-trip ---

    @Test
    fun backup_importsLegacyV1AndMigratesTagsAndGoals() {
        val now = 1_700_000_000_000L
        val legacyV1 = """
            {
              "format": "sway_backup",
              "schemaVersion": 1,
              "exportedAt": $now,
              "settings": {
                "userName": "OldUser",
                "userDescription": "v1 bio",
                "hasCompletedOnboarding": true,
                "themeMode": "dark",
                "weekStartDay": "sunday",
                "timeFormatMode": "24h",
                "startScreen": "notes",
                "hasSeededSampleData": true,
                "disableSampleReseed": true
              },
              "avatarBase64": null,
              "notes": [
                {"id": 1, "title": "Legacy Note", "body": "Body", "notebook": "Archive", "tag": "CustomTag", "colorKey": "blue", "isPinned": false, "isShortcut": false, "isSample": false, "createdAt": $now, "updatedAt": $now}
              ],
              "tasks": [
                {"id": 2, "title": "Legacy Task", "dueDateMillis": $now, "dueTimeMinutes": 600, "status": "todo", "tag": "Urgent", "colorKey": "lavender", "completedAt": null, "isSample": false, "createdAt": $now, "updatedAt": $now}
              ],
              "events": [],
              "goals": [
                {"id": 3, "title": "Old Goal", "iconKey": "school", "colorKey": "lavender", "currentCount": 4, "targetCount": 10, "isSample": false, "createdAt": $now, "updatedAt": $now}
              ],
              "focusSessions": []
            }
        """.trimIndent()

        val parsed = SwayBackupManager.parseAndValidate(legacyV1).getOrThrow()
        assertEquals(1, parsed.sourceSchemaVersion)
        assertEquals("OldUser", parsed.settings.userName)
        assertEquals(1, parsed.goals.size)
        assertEquals(GoalType.STUDY.key, parsed.goals.first().type)
        assertEquals(GoalPeriod.ONE_TIME.key, parsed.goals.first().period)
        assertEquals(1, parsed.goalLogs.size)
        assertEquals(4.0, parsed.goalLogs.first().amount, 0.001)
        assertTrue(parsed.customOptions.any { it.category == CustomOptionCategory.NOTE_TAG.key && it.name == "CustomTag" })
        assertTrue(parsed.customOptions.any { it.category == CustomOptionCategory.NOTEBOOK.key && it.name == "Archive" })
        assertTrue(parsed.customOptions.any { it.category == CustomOptionCategory.TASK_LABEL.key && it.name == "Urgent" })
    }

    @Test
    fun backupV2_roundTripsAllNewFieldsAndPerTabSorts() {
        val payload = SwayBackupPayload(
            exportedAt = 1_700_000_000_000L,
            settings = UserSettings(
                userName = "Aryan",
                hasCompletedOnboarding = true,
                sortNotes = SortOrder.TITLE_ASC,
                sortTasks = SortOrder.OLDEST,
                sortGoals = SortOrder.NEWEST,
                sortCalendar = SortOrder.TITLE_ASC,
                persistedAchievements = PersistedAchievements(earlyBirdUnlocked = true, deepFocusUnlocked = true),
            ),
            avatarBytes = null,
            notes = listOf(NoteEntity(id = 1L, title = "N", body = "B", notebook = "Personal", tag = "Study", priority = "High")),
            tasks = listOf(TaskEntity(id = 2L, title = "T", description = "Desc", reminderOffsetMinutes = 10)),
            events = listOf(EventEntity(id = 3L, title = "E", dateMillis = 1_700_000_000_000L, startMinutes = 600, endMinutes = 660, reminderOffsetMinutes = 5)),
            goals = listOf(GoalEntity(id = 4L, title = "G", description = "Goal desc", type = GoalType.HABIT.key, period = GoalPeriod.DAILY.key, unit = "glasses", targetAmount = 8.0, isReminderEnabled = true, reminderTimeMinutes = 540)),
            goalLogs = listOf(GoalLogEntity(id = 5L, goalId = 4L, dateMillis = 1_700_000_000_000L, amount = 3.0, note = "Morning")),
            goalMilestones = emptyList(),
            customOptions = listOf(CustomOptionEntity(id = 6L, category = CustomOptionCategory.NOTE_PRIORITY.key, name = "Urgent", colorKey = "#EF4444")),
            focusSessions = listOf(FocusSessionEntity(id = 7L, dateMillis = 1_700_000_000_000L, durationMinutes = 25, linkedGoalId = 4L, note = "Deep")),
        )

        val json = SwayBackupManager.encodeToJson(payload)
        val parsed = SwayBackupManager.parseAndValidate(json).getOrThrow()
        assertEquals(SortOrder.TITLE_ASC, parsed.settings.sortNotes)
        assertEquals(SortOrder.OLDEST, parsed.settings.sortTasks)
        assertEquals(SortOrder.NEWEST, parsed.settings.sortGoals)
        assertEquals(SortOrder.TITLE_ASC, parsed.settings.sortCalendar)
        assertTrue(parsed.settings.persistedAchievements.earlyBirdUnlocked)
        assertEquals("High", parsed.notes.first().priority)
        assertEquals("Desc", parsed.tasks.first().description)
        assertEquals(10, parsed.tasks.first().reminderOffsetMinutes)
        assertEquals(5, parsed.events.first().reminderOffsetMinutes)
        assertEquals(1, parsed.goalLogs.size)
        assertEquals(1, parsed.customOptions.size)
        assertEquals(4L, parsed.focusSessions.first().linkedGoalId)
    }

    // --- 9. Real SQLite Room Migration v1 -> v2 test ---

    @Test
    fun roomMigration_1_to_2_preservesDataAndMigratesTagsAndGoals() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "sway_migration_test_${System.nanoTime()}.db"

        // Create authentic v1 SQLite database matching Sway v1.0.1 schema.
        val factory = FrameworkSQLiteOpenHelperFactory()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(
                object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `notebook` TEXT NOT NULL, `tag` TEXT NOT NULL, `colorKey` TEXT NOT NULL, `isPinned` INTEGER NOT NULL, `isShortcut` INTEGER NOT NULL, `isSample` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `dueDateMillis` INTEGER, `dueTimeMinutes` INTEGER, `status` TEXT NOT NULL, `tag` TEXT NOT NULL, `colorKey` TEXT NOT NULL, `completedAt` INTEGER, `isSample` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE `events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `dateMillis` INTEGER NOT NULL, `startMinutes` INTEGER NOT NULL, `endMinutes` INTEGER NOT NULL, `isBreak` INTEGER NOT NULL, `isFocusBlock` INTEGER NOT NULL, `colorKey` TEXT NOT NULL, `notes` TEXT NOT NULL, `isSample` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE `goals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `iconKey` TEXT NOT NULL, `colorKey` TEXT NOT NULL, `currentCount` INTEGER NOT NULL, `targetCount` INTEGER NOT NULL, `isSample` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE `focus_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateMillis` INTEGER NOT NULL, `durationMinutes` INTEGER NOT NULL, `isSample` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")

                        val t = 1_700_000_000_000L
                        db.execSQL("INSERT INTO `notes` (`title`, `body`, `notebook`, `tag`, `colorKey`, `isPinned`, `isShortcut`, `isSample`, `createdAt`, `updatedAt`) VALUES ('My Old Note', 'Saved body', 'Hobbies', 'LegacyTag', 'blue', 1, 0, 0, $t, $t)")
                        db.execSQL("INSERT INTO `tasks` (`title`, `dueDateMillis`, `dueTimeMinutes`, `status`, `tag`, `colorKey`, `completedAt`, `isSample`, `createdAt`, `updatedAt`) VALUES ('My Old Task', $t, 600, 'todo', 'CustomLabel', 'lavender', NULL, 0, $t, $t)")
                        db.execSQL("INSERT INTO `events` (`title`, `dateMillis`, `startMinutes`, `endMinutes`, `isBreak`, `isFocusBlock`, `colorKey`, `notes`, `isSample`, `createdAt`, `updatedAt`) VALUES ('Old Event', $t, 600, 660, 0, 1, 'pink', 'Notes', 0, $t, $t)")
                        db.execSQL("INSERT INTO `goals` (`title`, `iconKey`, `colorKey`, `currentCount`, `targetCount`, `isSample`, `createdAt`, `updatedAt`) VALUES ('Finish Book', 'menu_book', 'yellow', 6, 12, 0, $t, $t)")
                        db.execSQL("INSERT INTO `focus_sessions` (`dateMillis`, `durationMinutes`, `isSample`, `createdAt`) VALUES ($t, 45, 0, $t)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                },
            )
            .build()
        factory.create(config).writableDatabase.close()

        // Open with Room v3 applying real MIGRATION_1_2 + MIGRATION_2_3 (NO destructive fallback!).
        val migratedDb = Room.databaseBuilder(context, SwayDatabase::class.java, dbName)
            .addMigrations(SwayDatabase.MIGRATION_1_2, SwayDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val dao = migratedDb.swayDao()
            val notes = dao.getAllNotes()
            assertEquals(1, notes.size)
            assertEquals("My Old Note", notes[0].title)
            assertEquals("", notes[0].priority)

            val tasks = dao.getAllTasks()
            assertEquals(1, tasks.size)
            assertEquals("", tasks[0].description)

            val events = dao.getAllEvents()
            assertEquals(1, events.size)
            assertNull(events[0].reminderOffsetMinutes)

            val goals = dao.getAllGoals()
            assertEquals(1, goals.size)
            assertEquals(GoalType.STUDY.key, goals[0].type)
            assertEquals(GoalPeriod.ONE_TIME.key, goals[0].period)
            assertEquals(12.0, goals[0].targetAmount, 0.001)

            val goalLogs = dao.getAllGoalLogs()
            assertEquals(1, goalLogs.size)
            assertEquals(6.0, goalLogs[0].amount, 0.001)

            val customOptions = dao.getAllCustomOptions()
            assertNotNull(customOptions.firstOrNull { it.category == CustomOptionCategory.NOTE_TAG.key && it.name == "LegacyTag" })
            assertNotNull(customOptions.firstOrNull { it.category == CustomOptionCategory.NOTEBOOK.key && it.name == "Hobbies" })
            assertNotNull(customOptions.firstOrNull { it.category == CustomOptionCategory.TASK_LABEL.key && it.name == "CustomLabel" })

            val focus = dao.getAllFocusSessions()
            assertEquals(1, focus.size)
            assertEquals(45, focus[0].durationMinutes)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
