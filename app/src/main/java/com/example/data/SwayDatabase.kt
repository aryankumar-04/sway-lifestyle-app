package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        NoteEntity::class,
        TaskEntity::class,
        EventEntity::class,
        GoalEntity::class,
        GoalLogEntity::class,
        GoalMilestoneEntity::class,
        CustomOptionEntity::class,
        FocusSessionEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class SwayDatabase : RoomDatabase() {
    abstract fun swayDao(): SwayDao

    companion object {
        @Volatile
        private var instance: SwayDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Add new columns to existing v1 tables with safe defaults.
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `priority` TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `description` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `reminderOffsetMinutes` INTEGER DEFAULT NULL")

                db.execSQL("ALTER TABLE `events` ADD COLUMN `reminderOffsetMinutes` INTEGER DEFAULT NULL")

                db.execSQL("ALTER TABLE `goals` ADD COLUMN `description` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `type` TEXT NOT NULL DEFAULT 'study'")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `period` TEXT NOT NULL DEFAULT 'one_time'")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `isYesNo` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `activityName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `unit` TEXT NOT NULL DEFAULT 'lessons'")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `targetAmount` REAL NOT NULL DEFAULT 10.0")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `startDateMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `endDateMillis` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `activeDaysMask` INTEGER NOT NULL DEFAULT 127")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `isReminderEnabled` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `reminderTimeMinutes` INTEGER DEFAULT NULL")

                db.execSQL("ALTER TABLE `focus_sessions` ADD COLUMN `linkedGoalId` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `focus_sessions` ADD COLUMN `note` TEXT NOT NULL DEFAULT ''")

                // 2. Create new v2 tables matching Room entity definitions.
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `goal_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `goalId` INTEGER NOT NULL,
                        `dateMillis` INTEGER NOT NULL,
                        `amount` REAL NOT NULL,
                        `linkedFocusSessionId` INTEGER,
                        `note` TEXT NOT NULL DEFAULT '',
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`goalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_logs_goalId` ON `goal_logs` (`goalId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_logs_dateMillis` ON `goal_logs` (`dateMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `goal_milestones` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `goalId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `isDone` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `completedAt` INTEGER,
                        FOREIGN KEY(`goalId`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_milestones_goalId` ON `goal_milestones` (`goalId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_options` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `category` TEXT NOT NULL,
                        `name` TEXT NOT NULL COLLATE NOCASE,
                        `colorKey` TEXT NOT NULL DEFAULT '#8B5CF6',
                        `sortOrder` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_custom_options_category_name` ON `custom_options` (`category`, `name`)",
                )

                // 3. Migrate existing goal data: One-time Study goals preserving progress & target.
                db.execSQL(
                    """
                    UPDATE `goals`
                    SET `type` = 'study',
                        `period` = 'one_time',
                        `unit` = 'lessons',
                        `targetAmount` = CASE WHEN `targetCount` > 0 THEN CAST(`targetCount` AS REAL) ELSE 10.0 END,
                        `startDateMillis` = `createdAt`,
                        `activeDaysMask` = 127
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `goal_logs` (`goalId`, `dateMillis`, `amount`, `linkedFocusSessionId`, `note`, `createdAt`)
                    SELECT `id`, `updatedAt`, CAST(`currentCount` AS REAL), NULL, 'Migrated progress', `updatedAt`
                    FROM `goals`
                    WHERE `currentCount` > 0
                    """.trimIndent(),
                )

                // 4. Migrate existing custom note tags, notebooks, and task labels into custom_options.
                val now = System.currentTimeMillis()
                db.query("SELECT DISTINCT `tag` FROM `notes` WHERE TRIM(`tag`) != ''").use { c ->
                    val presets = SwayDefaults.defaultNoteTags.map { it.lowercase() }.toSet()
                    val seen = mutableSetOf<String>()
                    var order = 0
                    while (c.moveToNext()) {
                        val raw = c.getString(0)?.trim().orEmpty()
                        val cleaned = raw.take(CUSTOM_OPTION_MAX_LENGTH)
                        val low = cleaned.lowercase()
                        if (cleaned.isNotEmpty() && low !in presets && seen.add(low)) {
                            db.execSQL(
                                "INSERT OR IGNORE INTO `custom_options` (`category`, `name`, `colorKey`, `sortOrder`, `createdAt`) VALUES (?, ?, ?, ?, ?)",
                                arrayOf<Any>("note_tag", cleaned, "#8B5CF6", order++, now),
                            )
                        }
                    }
                }
                db.query("SELECT DISTINCT `notebook` FROM `notes` WHERE TRIM(`notebook`) != ''").use { c ->
                    val defaults = SwayDefaults.defaultNotebooks.map { it.lowercase() }.toSet()
                    val seen = mutableSetOf<String>()
                    var order = 0
                    while (c.moveToNext()) {
                        val raw = c.getString(0)?.trim().orEmpty()
                        val cleaned = raw.take(CUSTOM_OPTION_MAX_LENGTH)
                        val low = cleaned.lowercase()
                        if (cleaned.isNotEmpty() && low !in defaults && seen.add(low)) {
                            db.execSQL(
                                "INSERT OR IGNORE INTO `custom_options` (`category`, `name`, `colorKey`, `sortOrder`, `createdAt`) VALUES (?, ?, ?, ?, ?)",
                                arrayOf<Any>("notebook", cleaned, "#8B5CF6", order++, now),
                            )
                        }
                    }
                }
                db.query("SELECT DISTINCT `tag` FROM `tasks` WHERE TRIM(`tag`) != ''").use { c ->
                    val defaults = SwayDefaults.defaultTaskLabels.map { it.first.lowercase() }.toSet()
                    val seen = mutableSetOf<String>()
                    var order = 0
                    while (c.moveToNext()) {
                        val raw = c.getString(0)?.trim().orEmpty()
                        val cleaned = raw.take(CUSTOM_OPTION_MAX_LENGTH)
                        val low = cleaned.lowercase()
                        if (cleaned.isNotEmpty() && low !in defaults && seen.add(low)) {
                            db.execSQL(
                                "INSERT OR IGNORE INTO `custom_options` (`category`, `name`, `colorKey`, `sortOrder`, `createdAt`) VALUES (?, ?, ?, ?, ?)",
                                arrayOf<Any>("task_label", cleaned, "#8B5CF6", order++, now),
                            )
                        }
                    }
                }
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `isPinned` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `isPinned` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): SwayDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SwayDatabase::class.java,
                    "sway_offline.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
