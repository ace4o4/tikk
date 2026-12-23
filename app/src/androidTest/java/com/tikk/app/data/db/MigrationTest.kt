package com.tikk.app.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        TikkDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrate1To3() {
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL(
                "INSERT INTO task_lists (id, name, emoji, colorHex, sortOrder) VALUES (1, 'Today', 'sun', '#5B7CFF', 0)"
            )
            execSQL(
                """
                INSERT INTO tasks (id, title, notes, listId, scheduledDateEpochDay, priority, isDone, completedAt, reminderAt, sortOrder, createdAt)
                VALUES (1, 'Test Task', '', 1, 20000, 1, 0, NULL, NULL, 0, 1700000000000)
                """.trimIndent()
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(
            TEST_DB,
            5,
            true,
            TikkDatabase.MIGRATION_1_2,
            TikkDatabase.MIGRATION_2_3,
            TikkDatabase.MIGRATION_3_4,
            TikkDatabase.MIGRATION_4_5
        )
        db.query("SELECT uuid, title, recurrenceSeriesId, originalDate FROM tasks WHERE id = 1").use { cursor ->
            assert(cursor.moveToFirst())
            assert(cursor.getString(0).isNotBlank())
            assert(cursor.getString(1) == "Test Task")
        }
        db.close()
    }

    companion object {
        private const val TEST_DB = "tikk-migration-test.db"
    }
}

