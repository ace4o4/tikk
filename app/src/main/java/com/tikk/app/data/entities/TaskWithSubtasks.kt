package com.tikk.app.data.entities

import androidx.room.Embedded
import androidx.room.Relation

data class TaskWithSubtasks(
    @Embedded val task: Task,
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val subtasks: List<Subtask>
) {
    val orderedSubtasks: List<Subtask>
        get() = subtasks.sortedBy { it.sortOrder }
}

