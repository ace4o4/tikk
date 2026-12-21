package com.tikk.app.data.entities

import androidx.room.Embedded
import androidx.room.Relation

data class PlanWithMilestones(
    @Embedded val plan: Plan,
    @Relation(
        parentColumn = "id",
        entityColumn = "planId"
    )
    val milestones: List<PlanMilestone>
) {
    val orderedMilestones: List<PlanMilestone>
        get() = milestones.sortedBy { it.sortOrder }
}

