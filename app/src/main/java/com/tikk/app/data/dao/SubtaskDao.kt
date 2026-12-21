package com.tikk.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.tikk.app.data.entities.Subtask

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY sortOrder ASC, id ASC")
    suspend fun getForTask(taskId: Long): List<Subtask>

    @Query("SELECT * FROM subtasks ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<Subtask>

    @Query("SELECT MAX(sortOrder) FROM subtasks WHERE taskId = :taskId")
    suspend fun getMaxSortOrder(taskId: Long): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subtask: Subtask): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subtasks: List<Subtask>)

    @Update
    suspend fun update(subtask: Subtask)

    @Update
    suspend fun updateAll(subtasks: List<Subtask>)

    @Query("UPDATE subtasks SET isDone = :isDone WHERE taskId = :taskId")
    suspend fun setAllDoneForTask(taskId: Long, isDone: Boolean)

    @Delete
    suspend fun delete(subtask: Subtask)

    @Query("DELETE FROM subtasks WHERE id = :subtaskId")
    suspend fun deleteById(subtaskId: Long)

    @Query("DELETE FROM subtasks")
    suspend fun deleteAll()
}

