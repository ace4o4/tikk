package com.tikk.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskWithSubtasks
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface TaskDao {
    @Transaction
    @Query("SELECT * FROM tasks ORDER BY sortOrder ASC, id ASC")
    fun observeAllWithSubtasks(): Flow<List<TaskWithSubtasks>>

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllWithSubtasks(): List<TaskWithSubtasks>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun observeByIdWithSubtasks(taskId: Long): Flow<TaskWithSubtasks?>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getByIdWithSubtasks(taskId: Long): TaskWithSubtasks?

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getById(taskId: Long): Task?

    @Query("SELECT * FROM tasks WHERE reminderAt IS NOT NULL AND reminderAt > :now AND isDone = 0")
    suspend fun getPendingReminders(now: Long): List<Task>

    @Query("SELECT MAX(sortOrder) FROM tasks WHERE listId = :listId")
    suspend fun getMaxSortOrder(listId: Long): Int?

    @Query("SELECT COUNT(*) FROM tasks WHERE isDone = 1")
    fun observeTotalCompletedCount(): Flow<Int>

    @Query("SELECT * FROM tasks WHERE isDone = 0 AND (listId = :todayListId OR dueDate = :today) ORDER BY sortOrder ASC, id ASC LIMIT :limit")
    suspend fun getTopOpenTodayTasks(todayListId: Long, today: LocalDate, limit: Int): List<Task>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<Task>)

    @Update
    suspend fun update(task: Task)

    @Update
    suspend fun updateAll(tasks: List<Task>)

    @Delete
    suspend fun delete(task: Task)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteById(taskId: Long)

    @Query("DELETE FROM tasks WHERE listId = :listId AND isDone = 1")
    suspend fun deleteCompletedInList(listId: Long)

    @Query("DELETE FROM tasks WHERE (listId = :todayListId OR dueDate = :today) AND isDone = 1")
    suspend fun deleteCompletedInToday(todayListId: Long, today: LocalDate)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}

