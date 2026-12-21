package com.tikk.app.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "task_lists")
data class TaskList(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val emoji: String,
    val colorHex: String,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

