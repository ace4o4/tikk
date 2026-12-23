package com.tikk.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tikk.app.data.dao.DailyStatDao
import com.tikk.app.data.dao.PlanDao
import com.tikk.app.data.dao.RecurrenceDao
import com.tikk.app.data.dao.SubtaskDao
import com.tikk.app.data.dao.TaskDao
import com.tikk.app.data.dao.TaskListDao
import com.tikk.app.data.entities.DailyStat
import com.tikk.app.data.entities.Plan
import com.tikk.app.data.entities.PlanMilestone
import com.tikk.app.data.entities.RecurrenceException
import com.tikk.app.data.entities.RecurrenceSeries
import com.tikk.app.data.entities.Subtask
import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskList

@Database(
    entities = [
        TaskList::class,
        Task::class,
        Subtask::class,
        DailyStat::class,
        Plan::class,
        PlanMilestone::class,
        RecurrenceSeries::class,
        RecurrenceException::class
    ],
    version = 5,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class TikkDatabase : RoomDatabase() {
    abstract fun taskListDao(): TaskListDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun dailyStatDao(): DailyStatDao
    abstract fun planDao(): PlanDao
    abstract fun recurrenceDao(): RecurrenceDao

    companion object {
        const val TODAY_LIST_ID = 1L
        const val PERSONAL_LIST_ID = 2L

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN planId INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN milestoneId INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_isDone ON tasks(isDone)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS plans (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        iconKey TEXT NOT NULL,
                        colorHex TEXT NOT NULL,
                        targetDate INTEGER,
                        notes TEXT,
                        isAchieved INTEGER NOT NULL,
                        achievedAt INTEGER,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS plan_milestones (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        planId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        isDone INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        FOREIGN KEY(planId) REFERENCES plans(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_plan_milestones_planId ON plan_milestones(planId)")
                db.execSQL("UPDATE task_lists SET emoji = 'sun' WHERE id = 1")
                db.execSQL("UPDATE task_lists SET emoji = 'home' WHERE id = 2")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                db.execSQL("ALTER TABLE task_lists ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE task_lists ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT $now")
                db.execSQL("UPDATE task_lists SET uuid = 'list-' || id WHERE uuid = ''")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_task_lists_uuid ON task_lists(uuid)")

                db.execSQL("ALTER TABLE tasks ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tasks ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT $now")
                db.execSQL("UPDATE tasks SET uuid = 'task-' || id WHERE uuid = ''")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_tasks_uuid ON tasks(uuid)")

                db.execSQL("ALTER TABLE subtasks ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE subtasks ADD COLUMN createdAt INTEGER NOT NULL DEFAULT $now")
                db.execSQL("ALTER TABLE subtasks ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT $now")
                db.execSQL("UPDATE subtasks SET uuid = 'sub-' || id WHERE uuid = ''")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_subtasks_uuid ON subtasks(uuid)")

                db.execSQL("ALTER TABLE daily_stats ADD COLUMN isPaused INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE daily_stats ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT $now")

                db.execSQL("ALTER TABLE plans ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plans ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT $now")
                db.execSQL("UPDATE plans SET uuid = 'plan-' || id WHERE uuid = ''")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_plans_uuid ON plans(uuid)")

                db.execSQL("ALTER TABLE plan_milestones ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE plan_milestones ADD COLUMN createdAt INTEGER NOT NULL DEFAULT $now")
                db.execSQL("ALTER TABLE plan_milestones ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT $now")
                db.execSQL("UPDATE plan_milestones SET uuid = 'ms-' || id WHERE uuid = ''")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_plan_milestones_uuid ON plan_milestones(uuid)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recurrence_series (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        uuid TEXT NOT NULL,
                        listId INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        notes TEXT,
                        priority INTEGER NOT NULL DEFAULT 0,
                        reminderMinutesOfDay INTEGER,
                        frequency TEXT NOT NULL,
                        interval INTEGER NOT NULL DEFAULT 1,
                        weekdaysMask INTEGER NOT NULL DEFAULT 0,
                        dayOfMonth INTEGER,
                        isLastDayOfMonth INTEGER NOT NULL DEFAULT 0,
                        startDate INTEGER NOT NULL,
                        endDate INTEGER,
                        maxOccurrences INTEGER,
                        afterCompletion INTEGER NOT NULL DEFAULT 0,
                        isActive INTEGER NOT NULL DEFAULT 1,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(listId) REFERENCES task_lists(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recurrence_series_listId ON recurrence_series(listId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_recurrence_series_uuid ON recurrence_series(uuid)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recurrence_exceptions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        uuid TEXT NOT NULL,
                        seriesId INTEGER NOT NULL,
                        originalDate INTEGER NOT NULL,
                        type TEXT NOT NULL,
                        movedToDate INTEGER,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(seriesId) REFERENCES recurrence_series(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_recurrence_exceptions_seriesId ON recurrence_exceptions(seriesId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_recurrence_exceptions_uuid ON recurrence_exceptions(uuid)")

                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceSeriesId INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN occurrenceDate INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_recurrenceSeriesId ON tasks(recurrenceSeriesId)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN originalDate INTEGER")
            }
        }

        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)

        fun create(context: Context): TikkDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                TikkDatabase::class.java,
                "tikk.db"
            )
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(*MIGRATIONS)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        val now = System.currentTimeMillis()
                        db.execSQL(
                            "INSERT OR IGNORE INTO task_lists (id, uuid, name, emoji, colorHex, sortOrder, createdAt, updatedAt) VALUES (1, '00000000-0000-0000-0000-000000000001', 'Today', 'sun', '#5B7CFF', 0, $now, $now)"
                        )
                        db.execSQL(
                            "INSERT OR IGNORE INTO task_lists (id, uuid, name, emoji, colorHex, sortOrder, createdAt, updatedAt) VALUES (2, '00000000-0000-0000-0000-000000000002', 'Personal', 'home', '#5B7CFF', 1, $now, $now)"
                        )
                    }
                })
                .build()
        }
    }
}
