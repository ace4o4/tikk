package com.tikk.app.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

enum class RecurrenceExceptionType {
    SKIPPED,
    MOVED,
    COMPLETED
}

@Entity(
    tableName = "recurrence_exceptions",
    foreignKeys = [
        ForeignKey(
            entity = RecurrenceSeries::class,
            parentColumns = ["id"],
            childColumns = ["seriesId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["seriesId"]),
        Index(value = ["uuid"], unique = true)
    ]
)
data class RecurrenceException(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val seriesId: Long,
    val originalDate: LocalDate,
    val type: RecurrenceExceptionType,
    val movedToDate: LocalDate? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

