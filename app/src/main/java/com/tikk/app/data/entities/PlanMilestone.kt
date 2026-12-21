package com.tikk.app.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "plan_milestones",
    foreignKeys = [
        ForeignKey(
            entity = Plan::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["planId"])]
)
data class PlanMilestone(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val planId: Long,
    val title: String,
    val isDone: Boolean = false,
    val sortOrder: Int = 0
)

