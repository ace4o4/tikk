package com.tikk.app.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

enum class RecurrenceFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY
}

enum class RecurrenceScope {
    THIS_ONLY,
    THIS_AND_FUTURE,
    ALL
}

@Entity(
    tableName = "recurrence_series",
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
        Index(value = ["uuid"], unique = true)
    ]
)
data class RecurrenceSeries(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val listId: Long,
    val title: String,
    val notes: String? = null,
    val priority: Int = 0,
    val reminderMinutesOfDay: Int? = null,
    val frequency: RecurrenceFrequency,
    val interval: Int = 1,
    val weekdaysMask: Int = 0,
    val dayOfMonth: Int? = null,
    val isLastDayOfMonth: Boolean = false,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val maxOccurrences: Int? = null,
    val afterCompletion: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

