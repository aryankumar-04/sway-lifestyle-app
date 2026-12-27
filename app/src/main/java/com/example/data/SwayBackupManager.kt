package com.example.data

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

data class SwayBackupPayload(
    val exportedAt: Long,
    val settings: UserSettings,
    val avatarBytes: ByteArray?,
    val notes: List<NoteEntity>,
    val tasks: List<TaskEntity>,
    val events: List<EventEntity>,
    val goals: List<GoalEntity>,
    val focusSessions: List<FocusSessionEntity>,
) {
    val summary: SwayBackupSummary
        get() = SwayBackupSummary(
            noteCount = notes.size,
            taskCount = tasks.size,
            eventCount = events.size,
            goalCount = goals.size,
            focusCount = focusSessions.size,
            hasPhoto = avatarBytes != null && avatarBytes.isNotEmpty(),
            exportedAt = exportedAt,
        )
}

data class SwayBackupSummary(
    val noteCount: Int,
    val taskCount: Int,
    val eventCount: Int,
    val goalCount: Int,
    val focusCount: Int,
    val hasPhoto: Boolean,
    val exportedAt: Long,
)

/**
 * Encodes and strictly validates single-file offline JSON backups using Android's built-in org.json.
 * No extra serialization dependencies or network access required.
 */
object SwayBackupManager {

    const val BACKUP_FORMAT = "sway_backup"
    const val SCHEMA_VERSION = 1
    const val MAX_BACKUP_BYTES = 16 * 1024 * 1024
    const val MAX_AVATAR_BYTES = 4 * 1024 * 1024

    fun defaultBase64Encode(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.NO_WRAP)

    fun defaultBase64Decode(encoded: String): ByteArray =
        Base64.decode(encoded, Base64.DEFAULT)

    fun encodeToJson(
        payload: SwayBackupPayload,
        base64Encode: (ByteArray) -> String = ::defaultBase64Encode,
    ): String {
        val root = JSONObject().apply {
            put("format", BACKUP_FORMAT)
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedAt", payload.exportedAt)

            put(
                "settings",
                JSONObject().apply {
                    put("userName", payload.settings.userName)
                    put("userDescription", payload.settings.userDescription)
                    put("hasCompletedOnboarding", payload.settings.hasCompletedOnboarding)
                    put("themeMode", payload.settings.themeMode.key)
                    put("weekStartDay", payload.settings.weekStartDay.key)
                    put("timeFormatMode", payload.settings.timeFormatMode.key)
                    put("startScreen", payload.settings.startScreen.key)
                    put("hasSeededSampleData", payload.settings.hasSeededSampleData)
                    put("disableSampleReseed", payload.settings.disableSampleReseed)
                },
            )

            if (payload.avatarBytes != null && payload.avatarBytes.isNotEmpty()) {
                put("avatarBase64", base64Encode(payload.avatarBytes))
            } else {
                put("avatarBase64", JSONObject.NULL)
            }

            put(
                "notes",
                JSONArray().apply {
                    payload.notes.forEach { n ->
                        put(
                            JSONObject().apply {
                                put("id", n.id)
                                put("title", n.title)
                                put("body", n.body)
                                put("notebook", n.notebook)
                                put("tag", n.tag)
                                put("colorKey", n.colorKey)
                                put("isPinned", n.isPinned)
                                put("isShortcut", n.isShortcut)
                                put("isSample", n.isSample)
                                put("createdAt", n.createdAt)
                                put("updatedAt", n.updatedAt)
                            },
                        )
                    }
                },
            )

            put(
                "tasks",
                JSONArray().apply {
                    payload.tasks.forEach { t ->
                        put(
                            JSONObject().apply {
                                put("id", t.id)
                                put("title", t.title)
                                put("dueDateMillis", t.dueDateMillis ?: JSONObject.NULL)
                                put("dueTimeMinutes", t.dueTimeMinutes ?: JSONObject.NULL)
                                put("status", t.status)
                                put("tag", t.tag)
                                put("colorKey", t.colorKey)
                                put("completedAt", t.completedAt ?: JSONObject.NULL)
                                put("isSample", t.isSample)
                                put("createdAt", t.createdAt)
                                put("updatedAt", t.updatedAt)
                            },
                        )
                    }
                },
            )

            put(
                "events",
                JSONArray().apply {
                    payload.events.forEach { e ->
                        put(
                            JSONObject().apply {
                                put("id", e.id)
                                put("title", e.title)
                                put("dateMillis", e.dateMillis)
                                put("startMinutes", e.startMinutes)
                                put("endMinutes", e.endMinutes)
                                put("isBreak", e.isBreak)
                                put("isFocusBlock", e.isFocusBlock)
                                put("colorKey", e.colorKey)
                                put("notes", e.notes)
                                put("isSample", e.isSample)
                                put("createdAt", e.createdAt)
                                put("updatedAt", e.updatedAt)
                            },
                        )
                    }
                },
            )

            put(
                "goals",
                JSONArray().apply {
                    payload.goals.forEach { g ->
                        put(
                            JSONObject().apply {
                                put("id", g.id)
                                put("title", g.title)
                                put("iconKey", g.iconKey)
                                put("colorKey", g.colorKey)
                                put("currentCount", g.currentCount)
                                put("targetCount", g.targetCount)
                                put("isSample", g.isSample)
                                put("createdAt", g.createdAt)
                                put("updatedAt", g.updatedAt)
                            },
                        )
                    }
                },
            )

            put(
                "focusSessions",
                JSONArray().apply {
                    payload.focusSessions.forEach { f ->
                        put(
                            JSONObject().apply {
                                put("id", f.id)
                                put("dateMillis", f.dateMillis)
                                put("durationMinutes", f.durationMinutes)
                                put("isSample", f.isSample)
                                put("createdAt", f.createdAt)
                            },
                        )
                    }
                },
            )
        }
        return root.toString()
    }

    fun parseAndValidate(
        jsonText: String,
        base64Decode: (String) -> ByteArray = ::defaultBase64Decode,
    ): Result<SwayBackupPayload> = runCatching {
        if (jsonText.isBlank()) {
            throw IllegalArgumentException("Backup file is empty.")
        }
        if (jsonText.length > MAX_BACKUP_BYTES) {
            throw IllegalArgumentException("Backup file is too large.")
        }

        val root = JSONObject(jsonText)
        val format = root.optString("format", "")
        if (format != BACKUP_FORMAT) {
            throw IllegalArgumentException("This file is not a valid Sway backup.")
        }
        val schemaVersion = root.optInt("schemaVersion", -1)
        if (schemaVersion != SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported backup version ($schemaVersion).")
        }
        val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())

        val settingsObj = root.optJSONObject("settings")
            ?: throw IllegalArgumentException("Backup is missing settings data.")
        val settings = UserSettings(
            userName = settingsObj.optString("userName", "").trim().take(PROFILE_NAME_MAX_LENGTH),
            userDescription = settingsObj.optString("userDescription", "").trim().take(PROFILE_DESC_MAX_LENGTH),
            avatarPath = null,
            hasCompletedOnboarding = settingsObj.optBoolean("hasCompletedOnboarding", true),
            themeMode = ThemeMode.fromKey(settingsObj.optString("themeMode", ThemeMode.SYSTEM.key)),
            weekStartDay = WeekStartDay.fromKey(settingsObj.optString("weekStartDay", WeekStartDay.MONDAY.key)),
            timeFormatMode = TimeFormatMode.fromKey(settingsObj.optString("timeFormatMode", TimeFormatMode.SYSTEM.key)),
            startScreen = StartScreen.fromKey(settingsObj.optString("startScreen", StartScreen.CREATE.key)),
            hasSeededSampleData = settingsObj.optBoolean("hasSeededSampleData", false),
            disableSampleReseed = settingsObj.optBoolean("disableSampleReseed", true),
        )

        val avatarBytes: ByteArray? = if (root.has("avatarBase64") && !root.isNull("avatarBase64")) {
            val encoded = root.getString("avatarBase64")
            if (encoded.isBlank()) {
                null
            } else {
                val decoded = runCatching { base64Decode(encoded) }
                    .getOrElse { throw IllegalArgumentException("Backup photo data is corrupted.") }
                if (decoded.size > MAX_AVATAR_BYTES) {
                    throw IllegalArgumentException("Backup photo exceeds maximum allowed size.")
                }
                decoded
            }
        } else {
            null
        }

        val notesArr = root.getJSONArray("notes")
        val notes = List(notesArr.length()) { idx ->
            val o = notesArr.getJSONObject(idx)
            NoteEntity(
                id = o.optLong("id", 0L).coerceAtLeast(0L),
                title = o.getString("title").take(100),
                body = o.optString("body", "").take(4000),
                notebook = o.optString("notebook", "Personal").ifBlank { "Personal" }.take(40),
                tag = o.optString("tag", "").take(32),
                colorKey = com.example.ui.theme.sanitizeColorKey(o.optString("colorKey", "lavender"), "lavender"),
                isPinned = o.optBoolean("isPinned", false),
                isShortcut = o.optBoolean("isShortcut", false),
                isSample = o.optBoolean("isSample", false),
                createdAt = o.optLong("createdAt", exportedAt),
                updatedAt = o.optLong("updatedAt", exportedAt),
            )
        }

        val tasksArr = root.getJSONArray("tasks")
        val tasks = List(tasksArr.length()) { idx ->
            val o = tasksArr.getJSONObject(idx)
            val statusKey = o.optString("status", TaskStatus.TODO.key)
            val validStatus = TaskStatus.fromKey(statusKey).key
            TaskEntity(
                id = o.optLong("id", 0L).coerceAtLeast(0L),
                title = o.getString("title").take(100),
                dueDateMillis = if (o.isNull("dueDateMillis")) null else o.getLong("dueDateMillis"),
                dueTimeMinutes = if (o.isNull("dueTimeMinutes")) null else o.getInt("dueTimeMinutes").coerceIn(0, 1439),
                status = validStatus,
                tag = o.optString("tag", "Medium").take(32),
                colorKey = com.example.ui.theme.sanitizeColorKey(o.optString("colorKey", "lavender"), "lavender"),
                completedAt = if (o.isNull("completedAt")) null else o.getLong("completedAt"),
                isSample = o.optBoolean("isSample", false),
                createdAt = o.optLong("createdAt", exportedAt),
                updatedAt = o.optLong("updatedAt", exportedAt),
            )
        }

        val eventsArr = root.getJSONArray("events")
        val events = List(eventsArr.length()) { idx ->
            val o = eventsArr.getJSONObject(idx)
            val startMin = o.getInt("startMinutes").coerceIn(0, 1438)
            val endMin = o.getInt("endMinutes").coerceIn(startMin + 1, 1439)
            EventEntity(
                id = o.optLong("id", 0L).coerceAtLeast(0L),
                title = o.getString("title").take(100),
                dateMillis = o.getLong("dateMillis"),
                startMinutes = startMin,
                endMinutes = endMin,
                isBreak = o.optBoolean("isBreak", false),
                isFocusBlock = o.optBoolean("isFocusBlock", false),
                colorKey = com.example.ui.theme.sanitizeColorKey(o.optString("colorKey", "pink"), "pink"),
                notes = o.optString("notes", "").take(1000),
                isSample = o.optBoolean("isSample", false),
                createdAt = o.optLong("createdAt", exportedAt),
                updatedAt = o.optLong("updatedAt", exportedAt),
            )
        }

        val goalsArr = root.getJSONArray("goals")
        val goals = List(goalsArr.length()) { idx ->
            val o = goalsArr.getJSONObject(idx)
            val target = o.getInt("targetCount").coerceIn(1, 999)
            GoalEntity(
                id = o.optLong("id", 0L).coerceAtLeast(0L),
                title = o.getString("title").take(80),
                iconKey = o.optString("iconKey", "school").ifBlank { "school" },
                colorKey = com.example.ui.theme.sanitizeColorKey(o.optString("colorKey", "lavender"), "lavender"),
                currentCount = o.optInt("currentCount", 0).coerceIn(0, target),
                targetCount = target,
                isSample = o.optBoolean("isSample", false),
                createdAt = o.optLong("createdAt", exportedAt),
                updatedAt = o.optLong("updatedAt", exportedAt),
            )
        }

        val focusArr = root.getJSONArray("focusSessions")
        val focusSessions = List(focusArr.length()) { idx ->
            val o = focusArr.getJSONObject(idx)
            FocusSessionEntity(
                id = o.optLong("id", 0L).coerceAtLeast(0L),
                dateMillis = o.getLong("dateMillis"),
                durationMinutes = o.getInt("durationMinutes").coerceIn(1, 600),
                isSample = o.optBoolean("isSample", false),
                createdAt = o.optLong("createdAt", exportedAt),
            )
        }

        SwayBackupPayload(
            exportedAt = exportedAt,
            settings = settings,
            avatarBytes = avatarBytes,
            notes = notes,
            tasks = tasks,
            events = events,
            goals = goals,
            focusSessions = focusSessions,
        )
    }
}
