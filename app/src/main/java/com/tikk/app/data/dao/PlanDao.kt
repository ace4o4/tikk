package com.tikk.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.tikk.app.data.entities.Plan
import com.tikk.app.data.entities.PlanMilestone
import com.tikk.app.data.entities.PlanWithMilestones
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanDao {
    @Transaction
    @Query("SELECT * FROM plans ORDER BY isAchieved ASC, createdAt DESC")
    fun observeAllPlansWithMilestones(): Flow<List<PlanWithMilestones>>

    @Transaction
    @Query("SELECT * FROM plans")
    suspend fun getAllPlansWithMilestones(): List<PlanWithMilestones>

    @Query("SELECT * FROM plans WHERE id = :planId")
    suspend fun getPlanById(planId: Long): Plan?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: Plan): Long

    @Update
    suspend fun updatePlan(plan: Plan)

    @Delete
    suspend fun deletePlan(plan: Plan)

    @Query("SELECT MAX(sortOrder) FROM plan_milestones WHERE planId = :planId")
    suspend fun getMaxMilestoneOrder(planId: Long): Int?

    @Query("SELECT * FROM plan_milestones WHERE planId = :planId ORDER BY sortOrder ASC")
    suspend fun getMilestonesForPlan(planId: Long): List<PlanMilestone>

    @Query("SELECT * FROM plan_milestones WHERE id = :milestoneId")
    suspend fun getMilestoneById(milestoneId: Long): PlanMilestone?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestone(milestone: PlanMilestone): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlans(plans: List<Plan>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestones(milestones: List<PlanMilestone>)

    @Update
    suspend fun updateMilestone(milestone: PlanMilestone)

    @Delete
    suspend fun deleteMilestone(milestone: PlanMilestone)

    @Query("DELETE FROM plan_milestones")
    suspend fun deleteAllMilestones()

    @Query("DELETE FROM plans")
    suspend fun deleteAllPlans()
}

