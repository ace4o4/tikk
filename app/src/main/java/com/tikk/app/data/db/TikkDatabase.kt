package com.tikk.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tikk.app.data.dao.DailyStatDao
import com.tikk.app.data.dao.SubtaskDao
import com.tikk.app.data.dao.TaskDao
import com.tikk.app.data.dao.TaskListDao
import com.tikk.app.data.entities.DailyStat
import com.tikk.app.data.entities.Subtask
import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskList

@Database(
    entities = [
        TaskList::class,
        Task::class,
        Subtask::class,
        DailyStat::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class TikkDatabase : RoomDatabase() {
    abstract fun taskListDao(): TaskListDao
    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun dailyStatDao(): DailyStatDao

    companion object {
        const val TODAY_LIST_ID = 1L
        const val PERSONAL_LIST_ID = 2L

        // Explicit migrations list (no destructive fallback)
        val MIGRATIONS: Array<Migration> = emptyArray()

        fun create(context: Context): TikkDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                TikkDatabase::class.java,
                "tikk.db"
            )
                .addMigrations(*MIGRATIONS)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        val now = System.currentTimeMillis()
                        db.execSQL(
                            "INSERT OR IGNORE INTO task_lists (id, name, emoji, colorHex, sortOrder, createdAt) VALUES (1, 'Today', '☀️', '#A55EFF', 0, $now)"
                        )
                        db.execSQL(
                            "INSERT OR IGNORE INTO task_lists (id, name, emoji, colorHex, sortOrder, createdAt) VALUES (2, 'Personal', '🏠', '#2ECC71', 1, $now)"
                        )
                    }
                })
                .build()
        }
    }
}

