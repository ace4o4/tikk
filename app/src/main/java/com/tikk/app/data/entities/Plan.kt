package com.tikk.app.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

@Entity(
    tableName = "plans",
    indices = [Index(value = ["uuid"], unique = true)]
)
data class Plan(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val title: String,
    val iconKey: String = "target",
    val colorHex: String = "#5B7CFF",
    val targetDate: LocalDate? = null,
    val notes: String? = null,
    val isAchieved: Boolean = false,
    val achievedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
