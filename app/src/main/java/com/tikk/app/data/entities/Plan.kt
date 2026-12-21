package com.tikk.app.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "plans")
data class Plan(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val iconKey: String = "target",
    val colorHex: String = "#5B7CFF",
    val targetDate: LocalDate? = null,
    val notes: String? = null,
    val isAchieved: Boolean = false,
    val achievedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

