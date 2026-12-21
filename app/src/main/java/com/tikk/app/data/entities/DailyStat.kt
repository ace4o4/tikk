package com.tikk.app.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "daily_stats")
data class DailyStat(
    @PrimaryKey
    val date: LocalDate,
    val total: Int,
    val done: Int,
    val isPaused: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
