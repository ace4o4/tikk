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
import com.tikk.app.data.dao.SubtaskDao
import com.tikk.app.data.dao.TaskDao
import com.tikk.app.data.dao.TaskListDao
import com.tikk.app.data.entities.DailyStat
import com.tikk.app.data.entities.Plan
import com.tikk.app.data.entities.PlanMilestone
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
        PlanMilestone::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class TikkDatabase : RoomDatabase() {
    abstract fun taskListDao(): TaskListDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun dailyStatDao(): DailyStatDao
    abstract fun planDao(): PlanDao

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
                // Migrate legacy emoji list icons to SVG icon keys
                db.execSQL("UPDATE task_lists SET emoji = 'sun' WHERE id = 1")
                db.execSQL("UPDATE task_lists SET emoji = 'home' WHERE id = 2")
            }
        }

        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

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
                            "INSERT OR IGNORE INTO task_lists (id, name, emoji, colorHex, sortOrder, createdAt) VALUES (1, 'Today', 'sun', '#5B7CFF', 0, $now)"
                        )
                        db.execSQL(
                            "INSERT OR IGNORE INTO task_lists (id, name, emoji, colorHex, sortOrder, createdAt) VALUES (2, 'Personal', 'home', '#5B7CFF', 1, $now)"
                        )
                    }
                })
                .build()
        }
    }
}
