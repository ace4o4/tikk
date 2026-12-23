package com.tikk.app.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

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
        Index(value = ["isDone"]),
        Index(value = ["recurrenceSeriesId"]),
        Index(value = ["uuid"], unique = true)
    ]
)
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val listId: Long,
    val title: String,
    val notes: String? = null,
    val isDone: Boolean = false,
    val completedAt: Long? = null,
    val dueDate: LocalDate? = null,
    val originalDate: LocalDate? = null,
    val reminderAt: Long? = null,
    val priority: Int = 0,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val planId: Long? = null,
    val milestoneId: Long? = null,
    val recurrenceSeriesId: Long? = null,
    val occurrenceDate: LocalDate? = null
)
