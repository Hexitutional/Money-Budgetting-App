package com.example.budget.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.budget.data.local.entity.GoalContributionEntity
import kotlinx.coroutines.flow.Flow

/** Data access object for goal contributions. */
@Dao
interface GoalContributionDao {
    /** Inserts a contribution and returns its generated id. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(contribution: GoalContributionEntity): Long

    /** Updates an existing contribution. */
    @Update
    suspend fun update(contribution: GoalContributionEntity)

    /** Deletes the contribution with [id]. */
    @Query("DELETE FROM goal_contributions WHERE id = :id")
    suspend fun deleteById(id: Long)

    /** Observes contributions of [goalId], newest date first. */
    @Query("SELECT * FROM goal_contributions WHERE goalId = :goalId ORDER BY dateEpochDay DESC, id DESC")
    fun observeByGoal(goalId: Long): Flow<List<GoalContributionEntity>>

    /** Returns the contribution with [id], or null if it does not exist. */
    @Query("SELECT * FROM goal_contributions WHERE id = :id")
    suspend fun getById(id: Long): GoalContributionEntity?

    /** Observes total saved per goal in minor units. */
    @Query("SELECT goalId, SUM(amountMinor) AS savedMinor FROM goal_contributions GROUP BY goalId")
    fun observeSavedTotals(): Flow<List<GoalSavedRow>>

    /** Returns the total saved toward [goalId] in minor units. */
    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM goal_contributions WHERE goalId = :goalId")
    suspend fun getSavedMinor(goalId: Long): Long
}

/** Total saved toward one goal in minor units. */
data class GoalSavedRow(
    val goalId: Long,
    val savedMinor: Long,
)
