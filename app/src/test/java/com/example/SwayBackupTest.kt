package com.example

import com.example.data.EventEntity
import com.example.data.FocusSessionEntity
import com.example.data.GoalEntity
import com.example.data.NoteEntity
import com.example.data.StartScreen
import com.example.data.SwayBackupManager
import com.example.data.SwayBackupPayload
import com.example.data.TaskEntity
import com.example.data.TaskStatus
import com.example.data.ThemeMode
import com.example.data.TimeFormatMode
import com.example.data.UserSettings
import com.example.data.WeekStartDay
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SwayBackupTest {

    @Test
    fun backupRoundTrip_preservesEntitiesSettingsAndAvatar() {
        val avatar = byteArrayOf(1, 2, 3, 4, 5, 42, -1)
        val payload = SwayBackupPayload(
            exportedAt = 1_700_000_000_000L,
            settings = UserSettings(
                userName = "J.Snow",
                userDescription = "Building small habits every day.",
                avatarPath = "/ignored/local/path.jpg",
                hasCompletedOnboarding = true,
                themeMode = ThemeMode.DARK,
                weekStartDay = WeekStartDay.MONDAY,
                timeFormatMode = TimeFormatMode.H24,
                startScreen = StartScreen.TASKS,
                hasSeededSampleData = true,
                disableSampleReseed = true,
            ),
            avatarBytes = avatar,
            notes = listOf(
                NoteEntity(
                    id = 1L,
                    title = "Idea",
                    body = "Test note",
                    notebook = "Ideas",
                    tag = "Quick Idea",
                    isPinned = true,
                ),
            ),
            tasks = listOf(
                TaskEntity(
                    id = 2L,
                    title = "Ship Settings",
                    dueDateMillis = 1_700_000_000_000L,
                    dueTimeMinutes = 9 * 60 + 30,
                    status = TaskStatus.DONE.key,
                    completedAt = 1_700_000_100_000L,
                ),
            ),
            events = listOf(
                EventEntity(
                    id = 3L,
                    title = "Review",
                    dateMillis = 1_700_000_000_000L,
                    startMinutes = 14 * 60,
                    endMinutes = 15 * 60,
                    isFocusBlock = true,
                ),
            ),
            goals = listOf(
                GoalEntity(id = 4L, title = "Read 12 books", currentCount = 3, targetCount = 12),
            ),
            focusSessions = listOf(
                FocusSessionEntity(id = 5L, dateMillis = 1_700_000_000_000L, durationMinutes = 45),
            ),
        )

        val json = SwayBackupManager.encodeToJson(payload)
        val parsed = SwayBackupManager.parseAndValidate(json).getOrThrow()

        assertEquals("J.Snow", parsed.settings.userName)
        assertEquals("Building small habits every day.", parsed.settings.userDescription)
        assertEquals(ThemeMode.DARK, parsed.settings.themeMode)
        assertEquals(WeekStartDay.MONDAY, parsed.settings.weekStartDay)
        assertEquals(TimeFormatMode.H24, parsed.settings.timeFormatMode)
        assertEquals(StartScreen.TASKS, parsed.settings.startScreen)
        assertArrayEquals(avatar, parsed.avatarBytes)
        assertEquals(1, parsed.notes.size)
        assertEquals("Idea", parsed.notes.first().title)
        assertEquals(1, parsed.tasks.size)
        assertEquals(TaskStatus.DONE.key, parsed.tasks.first().status)
        assertEquals(1, parsed.events.size)
        assertEquals(1, parsed.goals.size)
        assertEquals(1, parsed.focusSessions.size)
        assertTrue(parsed.summary.hasPhoto)
    }

    @Test
    fun backupValidation_rejectsEmptyWrongFormatAndUnsupportedVersion() {
        assertTrue(SwayBackupManager.parseAndValidate("").isFailure)
        assertTrue(SwayBackupManager.parseAndValidate("{not json").isFailure)
        assertTrue(SwayBackupManager.parseAndValidate("""{"format":"other","schemaVersion":1}""").isFailure)
        assertTrue(SwayBackupManager.parseAndValidate("""{"format":"sway_backup","schemaVersion":99}""").isFailure)
        assertTrue(SwayBackupManager.parseAndValidate("""{"format":"sway_backup","schemaVersion":1}""").isFailure)
    }

    @Test
    fun customAndLegacyColorKeys_roundTripAndSanitizeOnImport() {
        val payload = SwayBackupPayload(
            exportedAt = 1_700_000_000_000L,
            settings = UserSettings(userName = "Aryan", hasCompletedOnboarding = true),
            avatarBytes = null,
            notes = listOf(
                NoteEntity(id = 1L, title = "Preset", body = "", notebook = "Personal", tag = "", colorKey = "pink"),
                NoteEntity(id = 2L, title = "Custom", body = "", notebook = "Work", tag = "", colorKey = "#12abef"),
                NoteEntity(id = 3L, title = "Invalid", body = "", notebook = "Ideas", tag = "", colorKey = "not-a-color"),
            ),
            tasks = listOf(
                TaskEntity(id = 4L, title = "Custom Task", colorKey = "#34C759"),
            ),
            events = listOf(
                EventEntity(
                    id = 5L,
                    title = "Custom Event",
                    dateMillis = 1_700_000_000_000L,
                    startMinutes = 600,
                    endMinutes = 660,
                    colorKey = "#ff6b35",
                ),
            ),
            goals = listOf(
                GoalEntity(id = 6L, title = "Custom Goal", colorKey = "#008080"),
            ),
            focusSessions = emptyList(),
        )

        val json = SwayBackupManager.encodeToJson(payload)
        val parsed = SwayBackupManager.parseAndValidate(json).getOrThrow()

        assertEquals("pink", parsed.notes[0].colorKey)
        assertEquals("#12ABEF", parsed.notes[1].colorKey)
        assertEquals("lavender", parsed.notes[2].colorKey)
        assertEquals("#34C759", parsed.tasks[0].colorKey)
        assertEquals("#FF6B35", parsed.events[0].colorKey)
        assertEquals("#008080", parsed.goals[0].colorKey)
    }
}
