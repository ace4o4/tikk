package com.tikk.app.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskList::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["listId"]),
        Index(value = ["dueDate"]),
        Index(value = ["isDone"])
    ]
)
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val listId: Long,
    val title: String,
    val notes: String? = null,
    val isDone: Boolean = false,
    val completedAt: Long? = null,
    val dueDate: LocalDate? = null,
    val reminderAt: Long? = null,
    val priority: Int = 0, // 0 none, 1 low, 2 med, 3 high
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val planId: Long? = null,
    val milestoneId: Long? = null
)
