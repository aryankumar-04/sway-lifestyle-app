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
    val goalLogs: List<GoalLogEntity> = emptyList(),
    val goalMilestones: List<GoalMilestoneEntity> = emptyList(),
    val customOptions: List<CustomOptionEntity> = emptyList(),
    val focusSessions: List<FocusSessionEntity>,
    val sourceSchemaVersion: Int = SwayBackupManager.SCHEMA_VERSION,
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
            goalLogCount = goalLogs.size,
            milestoneCount = goalMilestones.size,
            customOptionCount = customOptions.size,
            schemaVersion = sourceSchemaVersion,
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
    val goalLogCount: Int = 0,
    val milestoneCount: Int = 0,
    val customOptionCount: Int = 0,
    val schemaVersion: Int = SwayBackupManager.SCHEMA_VERSION,
)

/**
 * Encodes and strictly validates single-file offline JSON backups using Android's built-in org.json.
 * Exports schemaVersion 2 and seamlessly imports both legacy v1 (v1.0.1) and v2 backups.
 */
object SwayBackupManager {

    const val BACKUP_FORMAT = "sway_backup"
    const val SCHEMA_VERSION = 2
    const val LEGACY_SCHEMA_VERSION = 1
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
                    put("sortNotes", payload.settings.sortNotes.key)
                    put("sortTasks", payload.settings.sortTasks.key)
                    put("sortGoals", payload.settings.sortGoals.key)
                    put("sortCalendar", payload.settings.sortCalendar.key)
                    put("exactAlarmExplainedOnce", payload.settings.exactAlarmExplainedOnce)
                    put("hapticsEnabled", payload.settings.hapticsEnabled)
                    put("achEarlyBirdUnlocked", payload.settings.persistedAchievements.earlyBirdUnlocked)
                    put("achTaskMasterUnlocked", payload.settings.persistedAchievements.taskMasterUnlocked)
                    put("achDeepFocusUnlocked", payload.settings.persistedAchievements.deepFocusUnlocked)
                    put("quoteDeckRemaining", DailyQuotes.encodeIndices(payload.settings.quoteDeck.remainingIndices))
                    put("quoteCurrentIndex", payload.settings.quoteDeck.currentIndex)
                    put("quoteLastShownDay", payload.settings.quoteDeck.lastShownDayMillis)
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
                                put("priority", n.priority)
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
                                put("description", t.description)
                                put("dueDateMillis", t.dueDateMillis ?: JSONObject.NULL)
                                put("dueTimeMinutes", t.dueTimeMinutes ?: JSONObject.NULL)
                                put("status", t.status)
                                put("tag", t.tag)
                                put("colorKey", t.colorKey)
                                put("completedAt", t.completedAt ?: JSONObject.NULL)
                                put("reminderOffsetMinutes", t.reminderOffsetMinutes ?: JSONObject.NULL)
                                put("isPinned", t.isPinned)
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
                                put("reminderOffsetMinutes", e.reminderOffsetMinutes ?: JSONObject.NULL)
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
                                put("description", g.description)
                                put("type", g.type)
                                put("period", g.period)
                                put("isYesNo", g.isYesNo)
                                put("activityName", g.activityName)
                                put("unit", g.unit)
                                put("targetAmount", g.targetAmount)
                                put("startDateMillis", g.startDateMillis)
                                put("endDateMillis", g.endDateMillis ?: JSONObject.NULL)
                                put("activeDaysMask", g.activeDaysMask)
                                put("isReminderEnabled", g.isReminderEnabled)
                                put("reminderTimeMinutes", g.reminderTimeMinutes ?: JSONObject.NULL)
                                put("isPinned", g.isPinned)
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
                "goalLogs",
                JSONArray().apply {
                    payload.goalLogs.forEach { l ->
                        put(
                            JSONObject().apply {
                                put("id", l.id)
                                put("goalId", l.goalId)
                                put("dateMillis", l.dateMillis)
                                put("amount", l.amount)
                                put("linkedFocusSessionId", l.linkedFocusSessionId ?: JSONObject.NULL)
                                put("note", l.note)
                                put("createdAt", l.createdAt)
                            },
                        )
                    }
                },
            )

            put(
                "goalMilestones",
                JSONArray().apply {
                    payload.goalMilestones.forEach { m ->
                        put(
                            JSONObject().apply {
                                put("id", m.id)
                                put("goalId", m.goalId)
                                put("title", m.title)
                                put("isDone", m.isDone)
                                put("sortOrder", m.sortOrder)
                                put("completedAt", m.completedAt ?: JSONObject.NULL)
                            },
                        )
                    }
                },
            )

            put(
                "customOptions",
                JSONArray().apply {
                    payload.customOptions.forEach { c ->
                        put(
                            JSONObject().apply {
                                put("id", c.id)
                                put("category", c.category)
                                put("name", c.name)
                                put("colorKey", c.colorKey)
                                put("sortOrder", c.sortOrder)
                                put("createdAt", c.createdAt)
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
                                put("linkedGoalId", f.linkedGoalId ?: JSONObject.NULL)
                                put("note", f.note)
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
        if (schemaVersion != LEGACY_SCHEMA_VERSION && schemaVersion != SCHEMA_VERSION) {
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
            sortNotes = SortOrder.fromKey(settingsObj.optString("sortNotes", SortOrder.NEWEST.key)),
            sortTasks = SortOrder.fromKey(settingsObj.optString("sortTasks", SortOrder.NEWEST.key)),
            sortGoals = SortOrder.fromKey(settingsObj.optString("sortGoals", SortOrder.NEWEST.key)),
            sortCalendar = SortOrder.fromKey(settingsObj.optString("sortCalendar", SortOrder.NEWEST.key)),
            exactAlarmExplainedOnce = settingsObj.optBoolean("exactAlarmExplainedOnce", false),
            hapticsEnabled = settingsObj.optBoolean("hapticsEnabled", true),
            persistedAchievements = PersistedAchievements(
                earlyBirdUnlocked = settingsObj.optBoolean("achEarlyBirdUnlocked", false),
                taskMasterUnlocked = settingsObj.optBoolean("achTaskMasterUnlocked", false),
                deepFocusUnlocked = settingsObj.optBoolean("achDeepFocusUnlocked", false),
            ),
            quoteDeck = QuoteDeckState(
                remainingIndices = DailyQuotes.decodeIndices(settingsObj.optString("quoteDeckRemaining", "")),
                currentIndex = settingsObj.optInt("quoteCurrentIndex", -1),
                lastShownDayMillis = settingsObj.optLong("quoteLastShownDay", 0L),
            ),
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
                priority = o.optString("priority", "").take(CUSTOM_OPTION_MAX_LENGTH),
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
            val statusKey = o.optString("status", TaskStatus.TODO.key).ifBlank { TaskStatus.TODO.key }
            val safeStatus = if (statusKey.startsWith("custom_") || TaskStatus.entries.any { it.key == statusKey }) {
                statusKey
            } else {
                TaskStatus.fromKey(statusKey).key
            }
            val reminder = if (!o.has("reminderOffsetMinutes") || o.isNull("reminderOffsetMinutes")) {
                null
            } else {
                o.optInt("reminderOffsetMinutes", -1).takeIf { it >= 0 }
            }
            TaskEntity(
                id = o.optLong("id", 0L).coerceAtLeast(0L),
                title = o.getString("title").take(100),
                description = o.optString("description", "").take(TASK_DESCRIPTION_MAX_LENGTH),
                dueDateMillis = if (o.isNull("dueDateMillis")) null else o.getLong("dueDateMillis"),
                dueTimeMinutes = if (o.isNull("dueTimeMinutes")) null else o.getInt("dueTimeMinutes").coerceIn(0, 1439),
                status = safeStatus,
                tag = o.optString("tag", "Medium").take(32),
                colorKey = com.example.ui.theme.sanitizeColorKey(o.optString("colorKey", "lavender"), "lavender"),
                completedAt = if (o.isNull("completedAt")) null else o.getLong("completedAt"),
                reminderOffsetMinutes = reminder,
                isPinned = o.optBoolean("isPinned", false),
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
            val reminder = if (!o.has("reminderOffsetMinutes") || o.isNull("reminderOffsetMinutes")) {
                null
            } else {
                o.optInt("reminderOffsetMinutes", -1).takeIf { it >= 0 }
            }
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
                reminderOffsetMinutes = reminder,
                isSample = o.optBoolean("isSample", false),
                createdAt = o.optLong("createdAt", exportedAt),
                updatedAt = o.optLong("updatedAt", exportedAt),
            )
        }

        val goalsArr = root.getJSONArray("goals")
        val goals = List(goalsArr.length()) { idx ->
            val o = goalsArr.getJSONObject(idx)
            val target = o.getInt("targetCount").coerceIn(1, 9999)
            val createdAt = o.optLong("createdAt", exportedAt)
            val updatedAt = o.optLong("updatedAt", exportedAt)
            val targetAmt = if (o.has("targetAmount") && !o.isNull("targetAmount")) {
                o.optDouble("targetAmount", target.toDouble()).coerceAtLeast(1.0)
            } else {
                target.toDouble()
            }
            val startDate = if (o.has("startDateMillis") && !o.isNull("startDateMillis")) {
                o.optLong("startDateMillis", DateUtils.startOfDayMillis(createdAt))
            } else {
                DateUtils.startOfDayMillis(createdAt)
            }
            val endDate = if (!o.has("endDateMillis") || o.isNull("endDateMillis")) {
                null
            } else {
                o.optLong("endDateMillis")
            }
            val reminderTime = if (!o.has("reminderTimeMinutes") || o.isNull("reminderTimeMinutes")) {
                null
            } else {
                o.optInt("reminderTimeMinutes").coerceIn(0, 1439)
            }
            GoalEntity(
                id = o.optLong("id", 0L).coerceAtLeast(0L),
                title = o.getString("title").take(80),
                description = o.optString("description", "").take(GOAL_DESCRIPTION_MAX_LENGTH),
                type = GoalType.fromKey(o.optString("type", GoalType.STUDY.key)).key,
                period = GoalPeriod.fromKey(o.optString("period", GoalPeriod.ONE_TIME.key)).key,
                isYesNo = o.optBoolean("isYesNo", false),
                activityName = o.optString("activityName", "").take(CUSTOM_OPTION_MAX_LENGTH),
                unit = o.optString("unit", "lessons").ifBlank { "lessons" }.take(20),
                targetAmount = targetAmt,
                startDateMillis = startDate,
                endDateMillis = endDate,
                activeDaysMask = o.optInt("activeDaysMask", ALL_DAYS_MASK).let { if (it and ALL_DAYS_MASK == 0) ALL_DAYS_MASK else it and ALL_DAYS_MASK },
                isReminderEnabled = o.optBoolean("isReminderEnabled", false),
                reminderTimeMinutes = reminderTime,
                isPinned = o.optBoolean("isPinned", false),
                iconKey = o.optString("iconKey", "school").ifBlank { "school" },
                colorKey = com.example.ui.theme.sanitizeColorKey(o.optString("colorKey", "lavender"), "lavender"),
                currentCount = o.optInt("currentCount", 0).coerceIn(0, target),
                targetCount = target,
                isSample = o.optBoolean("isSample", false),
                createdAt = createdAt,
                updatedAt = updatedAt,
            )
        }

        // Migrate v1 goal progress into goal_logs if the backup had no goalLogs array.
        val goalLogs = if (root.has("goalLogs") && !root.isNull("goalLogs")) {
            val arr = root.getJSONArray("goalLogs")
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                val linkedSession = if (!o.has("linkedFocusSessionId") || o.isNull("linkedFocusSessionId")) {
                    null
                } else {
                    o.optLong("linkedFocusSessionId").takeIf { it > 0L }
                }
                GoalLogEntity(
                    id = o.optLong("id", 0L).coerceAtLeast(0L),
                    goalId = o.getLong("goalId"),
                    dateMillis = DateUtils.startOfDayMillis(o.getLong("dateMillis")),
                    amount = o.optDouble("amount", 1.0).coerceAtLeast(0.0),
                    linkedFocusSessionId = linkedSession,
                    note = o.optString("note", "").take(200),
                    createdAt = o.optLong("createdAt", exportedAt),
                )
            }
        } else {
            goals.filter { it.currentCount > 0 && it.id > 0L }.map { g ->
                GoalLogEntity(
                    id = 0L,
                    goalId = g.id,
                    dateMillis = DateUtils.startOfDayMillis(g.updatedAt),
                    amount = g.currentCount.toDouble(),
                    note = "Migrated progress",
                    createdAt = g.updatedAt,
                )
            }
        }

        val goalMilestones = if (root.has("goalMilestones") && !root.isNull("goalMilestones")) {
            val arr = root.getJSONArray("goalMilestones")
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                val completedAt = if (!o.has("completedAt") || o.isNull("completedAt")) null else o.optLong("completedAt")
                GoalMilestoneEntity(
                    id = o.optLong("id", 0L).coerceAtLeast(0L),
                    goalId = o.getLong("goalId"),
                    title = o.getString("title").take(100),
                    isDone = o.optBoolean("isDone", false),
                    sortOrder = o.optInt("sortOrder", idx),
                    completedAt = completedAt,
                )
            }
        } else {
            emptyList()
        }

        val customOptions = if (root.has("customOptions") && !root.isNull("customOptions")) {
            val arr = root.getJSONArray("customOptions")
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                CustomOptionEntity(
                    id = o.optLong("id", 0L).coerceAtLeast(0L),
                    category = o.getString("category"),
                    name = o.getString("name").trim().take(CUSTOM_OPTION_MAX_LENGTH),
                    colorKey = com.example.ui.theme.sanitizeColorKey(o.optString("colorKey", "#8B5CF6"), "#8B5CF6"),
                    sortOrder = o.optInt("sortOrder", idx),
                    createdAt = o.optLong("createdAt", exportedAt),
                )
            }.filter { it.name.isNotEmpty() }
        } else {
            // Migrate legacy v1 custom note tags, notebooks, and task labels.
            buildLegacyCustomOptions(notes, tasks, exportedAt)
        }

        val focusArr = root.getJSONArray("focusSessions")
        val focusSessions = List(focusArr.length()) { idx ->
            val o = focusArr.getJSONObject(idx)
            val linkedGoal = if (!o.has("linkedGoalId") || o.isNull("linkedGoalId")) {
                null
            } else {
                o.optLong("linkedGoalId").takeIf { it > 0L }
            }
            FocusSessionEntity(
                id = o.optLong("id", 0L).coerceAtLeast(0L),
                dateMillis = o.getLong("dateMillis"),
                durationMinutes = o.getInt("durationMinutes").coerceIn(1, 600),
                linkedGoalId = linkedGoal,
                note = o.optString("note", "").take(200),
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
            goalLogs = goalLogs,
            goalMilestones = goalMilestones,
            customOptions = customOptions,
            focusSessions = focusSessions,
            sourceSchemaVersion = schemaVersion,
        )
    }

    private fun buildLegacyCustomOptions(
        notes: List<NoteEntity>,
        tasks: List<TaskEntity>,
        now: Long,
    ): List<CustomOptionEntity> {
        val out = mutableListOf<CustomOptionEntity>()
        val tagPresets = SwayDefaults.defaultNoteTags.map { it.lowercase() }.toSet()
        val seenTags = mutableSetOf<String>()
        notes.forEach { n ->
            val cleaned = n.tag.trim().take(CUSTOM_OPTION_MAX_LENGTH)
            if (cleaned.isNotEmpty() && cleaned.lowercase() !in tagPresets && seenTags.add(cleaned.lowercase())) {
                out.add(CustomOptionEntity(category = CustomOptionCategory.NOTE_TAG.key, name = cleaned, createdAt = now))
            }
        }
        val nbPresets = SwayDefaults.defaultNotebooks.map { it.lowercase() }.toSet()
        val seenNb = mutableSetOf<String>()
        notes.forEach { n ->
            val cleaned = n.notebook.trim().take(CUSTOM_OPTION_MAX_LENGTH)
            if (cleaned.isNotEmpty() && cleaned.lowercase() !in nbPresets && seenNb.add(cleaned.lowercase())) {
                out.add(CustomOptionEntity(category = CustomOptionCategory.NOTEBOOK.key, name = cleaned, createdAt = now))
            }
        }
        val labelPresets = SwayDefaults.defaultTaskLabels.map { it.first.lowercase() }.toSet()
        val seenLabels = mutableSetOf<String>()
        tasks.forEach { t ->
            val cleaned = t.tag.trim().take(CUSTOM_OPTION_MAX_LENGTH)
            if (cleaned.isNotEmpty() && cleaned.lowercase() !in labelPresets && seenLabels.add(cleaned.lowercase())) {
                out.add(CustomOptionEntity(category = CustomOptionCategory.TASK_LABEL.key, name = cleaned, createdAt = now))
            }
        }
        return out
    }
}
